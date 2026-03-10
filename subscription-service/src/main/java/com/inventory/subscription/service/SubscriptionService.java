package com.inventory.subscription.service;

import com.inventory.subscription.enums.*;
import com.inventory.subscription.exception.CompanyNotFoundException;
import com.inventory.subscription.exception.PaymentNotFoundException;
import com.inventory.subscription.model.CompanyTenant;
import com.inventory.subscription.model.PaymentRecord;
import com.inventory.subscription.model.SystemSubscription;
import com.inventory.subscription.repository.CompanyTenantRepository;
import com.inventory.subscription.repository.PaymentRecordRepository;
import com.inventory.subscription.repository.SystemSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SubscriptionService {

    private final CompanyTenantRepository companyTenantRepository;
    private final SystemSubscriptionRepository systemSubscriptionRepository;
    private final PaymentRecordRepository paymentRecordRepository;

    /**
     * Register a new company with 12-month trial for both systems
     */
    public CompanyTenant registerNewCompanyWithTrial(Long orgId, String companyName, String contactEmail) {
        log.info("Registering new company with trial: orgId={}, companyName={}", orgId, companyName);
        
        // Check if company already exists
        if (companyTenantRepository.existsByOrgId(orgId)) {
            throw new IllegalArgumentException("Company with orgId " + orgId + " already exists");
        }

        // Create CompanyTenant with ACTIVE status
        CompanyTenant companyTenant = CompanyTenant.builder()
                .orgId(orgId)
                .companyName(companyName)
                .contactEmail(contactEmail)
                .status(CompanyStatus.ACTIVE)
                .build();

        companyTenant = companyTenantRepository.save(companyTenant);
        log.info("Created CompanyTenant with id={}", companyTenant.getId());

        // Calculate trial end date (12 months from today)
        LocalDate trialEndDate = LocalDate.now().plusMonths(12);

        // Create GINUMA subscription
        SystemSubscription ginumaSubscription = SystemSubscription.builder()
                .companyTenant(companyTenant)
                .systemName(SystemName.GINUMA)
                .status(SubscriptionStatus.TRIAL)
                .trialEndDate(trialEndDate)
                .validUntil(trialEndDate)
                .build();

        // Create INVENTORY subscription
        SystemSubscription inventorySubscription = SystemSubscription.builder()
                .companyTenant(companyTenant)
                .systemName(SystemName.INVENTORY)
                .status(SubscriptionStatus.TRIAL)
                .trialEndDate(trialEndDate)
                .validUntil(trialEndDate)
                .build();

        systemSubscriptionRepository.save(ginumaSubscription);
        systemSubscriptionRepository.save(inventorySubscription);

        log.info("Created trial subscriptions for both GINUMA and INVENTORY until {}", trialEndDate);

        return companyTenant;
    }

    /**
     * Block a company by orgId
     */
    public CompanyTenant blockCompany(Long orgId) {
        log.info("Blocking company with orgId={}", orgId);

        CompanyTenant companyTenant = companyTenantRepository.findByOrgId(orgId)
                .orElseThrow(() -> new CompanyNotFoundException(orgId));

        companyTenant.setStatus(CompanyStatus.BLOCKED);
        companyTenant = companyTenantRepository.save(companyTenant);

        log.info("Company with orgId={} has been blocked", orgId);
        return companyTenant;
    }

    /**
     * Submit a payment for approval
     */
    public PaymentRecord submitPayment(Long orgId, String systemName, BigDecimal amount, String proofDocumentUrl) {
        log.info("Submitting payment: orgId={}, system={}, amount={}", orgId, systemName, amount);

        CompanyTenant companyTenant = companyTenantRepository.findByOrgId(orgId)
                .orElseThrow(() -> new CompanyNotFoundException(orgId));

        SystemName system;
        try {
            system = SystemName.valueOf(systemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid system name: " + systemName + ". Must be GINUMA or INVENTORY");
        }

        PaymentRecord paymentRecord = PaymentRecord.builder()
                .companyTenant(companyTenant)
                .systemName(system)
                .amount(amount)
                .proofDocumentUrl(proofDocumentUrl)
                .approvalStatus(PaymentApprovalStatus.PENDING)
                .build();

        paymentRecord = paymentRecordRepository.save(paymentRecord);
        log.info("Payment submitted with id={}, status=PENDING", paymentRecord.getId());

        return paymentRecord;
    }

    /**
     * Approve a payment and extend subscription by 1 year
     */
    public PaymentRecord approvePayment(Long paymentId) {
        log.info("Approving payment with id={}", paymentId);

        PaymentRecord paymentRecord = paymentRecordRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));

        if (paymentRecord.getApprovalStatus() != PaymentApprovalStatus.PENDING) {
            throw new IllegalStateException("Payment is not in PENDING status. Current status: " + paymentRecord.getApprovalStatus());
        }

        // Set payment to APPROVED
        paymentRecord.setApprovalStatus(PaymentApprovalStatus.APPROVED);
        paymentRecord = paymentRecordRepository.save(paymentRecord);

        // Find the corresponding subscription
        CompanyTenant companyTenant = paymentRecord.getCompanyTenant();
        SystemName systemName = paymentRecord.getSystemName();

        SystemSubscription subscription = systemSubscriptionRepository
                .findByCompanyTenantAndSystemName(companyTenant, systemName)
                .orElseThrow(() -> new IllegalStateException(
                        "Subscription not found for company " + companyTenant.getOrgId() + " and system " + systemName));

        // Update subscription to PAID status
        subscription.setStatus(SubscriptionStatus.PAID);

        // Extend validUntil by 1 year
        LocalDate currentValidUntil = subscription.getValidUntil();
        LocalDate today = LocalDate.now();
        LocalDate newValidUntil;

        if (currentValidUntil == null || currentValidUntil.isBefore(today)) {
            // If expired or null, start from today
            newValidUntil = today.plusYears(1);
            log.info("Subscription was expired. Setting new validUntil from today: {}", newValidUntil);
        } else {
            // If still valid, extend from current valid date
            newValidUntil = currentValidUntil.plusYears(1);
            log.info("Extending subscription from current validUntil: {} to {}", currentValidUntil, newValidUntil);
        }

        subscription.setValidUntil(newValidUntil);
        systemSubscriptionRepository.save(subscription);

        log.info("Payment approved. Subscription extended to {}", newValidUntil);

        return paymentRecord;
    }

    /**
     * Get list of allowed systems for a company based on subscription status
     */
    @Transactional(readOnly = true)
    public List<String> getAllowedSystemsForCompany(Long orgId) {
        log.debug("Checking allowed systems for orgId={}", orgId);

        CompanyTenant companyTenant = companyTenantRepository.findByOrgId(orgId)
                .orElseThrow(() -> new CompanyNotFoundException(orgId));

        List<String> allowedSystems = new ArrayList<>();

        // Company must be ACTIVE (not BLOCKED)
        if (companyTenant.getStatus() != CompanyStatus.ACTIVE) {
            log.warn("Company orgId={} is BLOCKED. No systems allowed.", orgId);
            return allowedSystems;
        }

        // Get all subscriptions for this company
        List<SystemSubscription> subscriptions = systemSubscriptionRepository.findByCompanyTenant(companyTenant);
        LocalDate today = LocalDate.now();

        for (SystemSubscription subscription : subscriptions) {
            boolean isAllowed = false;

            if (subscription.getStatus() == SubscriptionStatus.TRIAL) {
                // TRIAL: Check if today is before trialEndDate
                if (subscription.getTrialEndDate() != null && today.isBefore(subscription.getTrialEndDate())) {
                    isAllowed = true;
                    log.debug("System {} allowed via TRIAL (ends: {})", subscription.getSystemName(), subscription.getTrialEndDate());
                }
            } else if (subscription.getStatus() == SubscriptionStatus.PAID) {
                // PAID: Check if today is before validUntil
                if (subscription.getValidUntil() != null && today.isBefore(subscription.getValidUntil())) {
                    isAllowed = true;
                    log.debug("System {} allowed via PAID subscription (valid until: {})", subscription.getSystemName(), subscription.getValidUntil());
                }
            }

            if (isAllowed) {
                allowedSystems.add(subscription.getSystemName().name());
            }
        }

        log.info("Allowed systems for orgId={}: {}", orgId, allowedSystems);
        return allowedSystems;
    }

    /**
     * Get company tenant by orgId
     */
    @Transactional(readOnly = true)
    public CompanyTenant getCompanyByOrgId(Long orgId) {
        return companyTenantRepository.findByOrgId(orgId)
                .orElseThrow(() -> new CompanyNotFoundException(orgId));
    }

    /**
     * Get all subscriptions for a company
     */
    @Transactional(readOnly = true)
    public List<SystemSubscription> getSubscriptionsByOrgId(Long orgId) {
        return systemSubscriptionRepository.findByCompanyTenant_OrgId(orgId);
    }

    /**
     * Get all payment records for a company
     */
    @Transactional(readOnly = true)
    public List<PaymentRecord> getPaymentsByOrgId(Long orgId) {
        return paymentRecordRepository.findByCompanyTenant_OrgId(orgId);
    }

    /**
     * Get all pending payments (for super admin)
     */
    @Transactional(readOnly = true)
    public List<PaymentRecord> getAllPendingPayments() {
        return paymentRecordRepository.findByApprovalStatus(PaymentApprovalStatus.PENDING);
    }

    /**
     * Get all companies (for super admin)
     */
    @Transactional(readOnly = true)
    public List<CompanyTenant> getAllCompanies() {
        log.info("Fetching all companies");
        return companyTenantRepository.findAll();
    }
}
