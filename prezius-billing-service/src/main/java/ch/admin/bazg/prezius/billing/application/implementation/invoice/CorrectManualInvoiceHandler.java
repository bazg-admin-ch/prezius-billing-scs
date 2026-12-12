package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CorrectManualInvoiceUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.domainservice.manualbilling.ManualBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectNonManualInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.FeeRubricNotAllowedForInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceVersionConflictException;
import ch.admin.bazg.prezius.billing.domain.exception.ManualBillingPositionNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class CorrectManualInvoiceHandler implements CorrectManualInvoiceUseCase {

    private final GetInvoicePort getInvoicePort;
    private final StoreInvoicePort storeInvoicePort;
    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    private final PublishSalesOrderCommandService publishSalesOrderCommandService;
    private final AccessibilityService accessibilityService;

    @Override
    @Retryable(retryFor = CorrectionBusinessIdCollisionException.class, maxAttempts = 3)
    public void process(final Input input) {
        final Invoice invoice = loadAndValidateInvoice(input);
        final ManualBilling manualBilling = getManualBilling(invoice);

        final List<Input.UpdatedPositionInput> updatedPositions = input.updatedPositions();
        final List<Input.NewPositionInput> newPositions = input.newPositions();

        final Map<UUID, ManualBillingPosition> existingPositionsById = manualBilling.getManualBillingPositions().stream()
                .collect(Collectors.toMap(ManualBillingPosition::getId, Function.identity()));

        validateInput(input, updatedPositions, newPositions, existingPositionsById);

        final InvoiceRecipient recipient = resolveRecipient(invoice);
        final CorrectionPlan correctionPlan = buildCorrectionPlan(
                manualBilling, updatedPositions, newPositions, existingPositionsById, recipient);

        invoice.correct(correctionPlan.snapshot());
        applyCorrectionPlan(manualBilling, correctionPlan);
        storeInvoicePort.storeCorrection(invoice);
        publishSalesOrderCommandService.publishCorrection(invoice);

        log.info("CorrectManualInvoiceUseCase: Corrected manual invoice {} with {} updated and {} new positions",
                invoice.getId(), updatedPositions.size(), newPositions.size());
    }

    private Invoice loadAndValidateInvoice(final Input input) {
        final Invoice invoice = getInvoicePort.findById(input.invoiceId())
                .orElseThrow(() -> new InvoiceByIdNotFoundException(input.invoiceId()));

        accessibilityService.validateAccessibility(invoice, input.authorizationInfo());

        if (invoice.getBillableKind() != BillableKind.MANUAL) {
            throw new CannotCorrectNonManualInvoiceException(invoice.getBusinessId(), invoice.getBillableKind());
        }

        if (invoice.getVersion() != input.invoiceVersion()) {
            throw new InvoiceVersionConflictException(input.invoiceVersion(), invoice.getVersion());
        }

        return invoice;
    }

    private ManualBilling getManualBilling(final Invoice invoice) {
        return invoice.getManualBilling()
                .orElseThrow(() -> new CannotCorrectNonManualInvoiceException(invoice.getBusinessId(), invoice.getBillableKind()));
    }

    private void validateInput(
            final Input input,
            final List<Input.UpdatedPositionInput> updatedPositions,
            final List<Input.NewPositionInput> newPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById) {
        validateExistingPositions(updatedPositions, existingPositionsById);
        validateTenantRestrictions(input.isBazgEmployee(), updatedPositions, newPositions, existingPositionsById);
        validateHasChangesOrAdditions(updatedPositions, newPositions, existingPositionsById);
    }

    private void validateTenantRestrictions(
            final boolean isBazgEmployee,
            final List<Input.UpdatedPositionInput> updatedPositions,
            final List<Input.NewPositionInput> newPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById) {
        if (!isBazgEmployee) {
            for (final var updatedPos : updatedPositions) {
                final FeeRubric rubric = existingPositionsById.get(updatedPos.positionId()).getFeeRubric();
                if (rubric != FeeRubric.HALLMARKING) {
                    throw new FeeRubricNotAllowedForInvoiceException(rubric);
                }
            }
            for (final var newPos : newPositions) {
                if (newPos.feeRubric() != FeeRubric.HALLMARKING) {
                    throw new FeeRubricNotAllowedForInvoiceException(newPos.feeRubric());
                }
            }
        }
    }

    private void validateExistingPositions(
            final List<Input.UpdatedPositionInput> updatedPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById) {
        for (final var updatedPos : updatedPositions) {
            if (!existingPositionsById.containsKey(updatedPos.positionId())) {
                throw new ManualBillingPositionNotFoundException(updatedPos.positionId());
            }
        }
    }

    private void validateHasChangesOrAdditions(
            final List<Input.UpdatedPositionInput> updatedPositions,
            final List<Input.NewPositionInput> newPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById) {
        final boolean hasUnchangedUpdatedPosition = updatedPositions.stream().anyMatch(up -> {
            final ManualBillingPosition existing = existingPositionsById.get(up.positionId());
            return existing.getCostNoVat().compareTo(up.costNoVat()) == 0;
        });

        if (hasUnchangedUpdatedPosition) {
            throw new ConstraintViolationException("Updated positions must have a changed amount", Set.of());
        }

        if (updatedPositions.isEmpty() && newPositions.isEmpty()) {
            throw new ConstraintViolationException("No positions updated or added with changed amounts", Set.of());
        }
    }

    private InvoiceRecipient resolveRecipient(final Invoice invoice) {
        return invoice.getRecipient(bpId ->
                getBusinessPartnersLocalPort.getById(bpId)
                        .orElseThrow(() -> new BusinessPartnerNotFoundException(bpId)));
    }

    private CorrectionPlan buildCorrectionPlan(
            final ManualBilling manualBilling,
            final List<Input.UpdatedPositionInput> updatedPositions,
            final List<Input.NewPositionInput> newPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById,
            final InvoiceRecipient recipient) {
        final Set<FeeRubric> affectedRubrics = determineAffectedRubrics(updatedPositions, newPositions, existingPositionsById);
        final List<UpdatedPosition> snapshotPositions = new ArrayList<>();
        final List<PositionUpdate> positionUpdates = new ArrayList<>();
        final List<ManualBillingPosition> newBillingPositions = createNewPositions(manualBilling, newPositions, recipient);

        final Set<UUID> processedPositionIds = createPositionUpdates(
                updatedPositions, existingPositionsById, recipient, positionUpdates, snapshotPositions);
        newBillingPositions.forEach(position ->
                snapshotPositions.add(new UpdatedPosition(position.getFeeRubric(), BigDecimal.ZERO, position.getCostWithVat())));
        addUnchangedPositionsSharingAffectedRubrics(existingPositionsById, processedPositionIds, affectedRubrics, snapshotPositions);

        return new CorrectionPlan(positionUpdates, newBillingPositions, new PositionCorrectionSnapshot(snapshotPositions));
    }

    private Set<UUID> createPositionUpdates(
            final List<Input.UpdatedPositionInput> updatedPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById,
            final InvoiceRecipient recipient,
            final List<PositionUpdate> positionUpdates,
            final List<UpdatedPosition> snapshotPositions) {
        final Set<UUID> processedPositionIds = new HashSet<>();
        for (final var up : updatedPositions) {
            final ManualBillingPosition existing = existingPositionsById.get(up.positionId());
            final BigDecimal previousCostWithVat = existing.getCostWithVat();
            final ManualBillingPosition recalculated = ManualBillingCalculationService.calculate(
                    existing.getPositionNumber(), existing.getFeeRubric(), up.costNoVat(), recipient);
            positionUpdates.add(new PositionUpdate(existing, recalculated));
            snapshotPositions.add(new UpdatedPosition(existing.getFeeRubric(), previousCostWithVat, recalculated.getCostWithVat()));
            processedPositionIds.add(existing.getId());
        }
        return processedPositionIds;
    }

    private List<ManualBillingPosition> createNewPositions(
            final ManualBilling manualBilling,
            final List<Input.NewPositionInput> newPositions,
            final InvoiceRecipient recipient) {
        int nextPositionNumber = manualBilling.getManualBillingPositions().stream()
                .mapToInt(ManualBillingPosition::getPositionNumber)
                .max()
                .orElse(0) + 1;
        final List<ManualBillingPosition> newBillingPositions = new ArrayList<>();
        for (final var np : newPositions) {
            newBillingPositions.add(ManualBillingCalculationService.calculate(
                    nextPositionNumber++, np.feeRubric(), np.costNoVat(), recipient));
        }
        return newBillingPositions;
    }

    private void applyCorrectionPlan(final ManualBilling manualBilling, final CorrectionPlan correctionPlan) {
        correctionPlan.positionUpdates().forEach(positionUpdate ->
                positionUpdate.existingPosition().updateCost(
                        positionUpdate.recalculatedPosition().getCostNoVat(),
                        positionUpdate.recalculatedPosition().getCostWithVat(),
                        positionUpdate.recalculatedPosition().getVat()));
        correctionPlan.newPositions().forEach(manualBilling::addPosition);
        recalculateTotals(manualBilling);
    }

    private Set<FeeRubric> determineAffectedRubrics(
            final List<Input.UpdatedPositionInput> updatedPositions,
            final List<Input.NewPositionInput> newPositions,
            final Map<UUID, ManualBillingPosition> existingPositionsById) {
        final Set<FeeRubric> affectedRubrics = new HashSet<>();
        for (final var up : updatedPositions) {
            final ManualBillingPosition existing = existingPositionsById.get(up.positionId());
            if (existing.getCostNoVat().compareTo(up.costNoVat()) != 0) {
                affectedRubrics.add(existing.getFeeRubric());
            }
        }
        for (final var np : newPositions) {
            affectedRubrics.add(np.feeRubric());
        }
        return affectedRubrics;
    }

    private void addUnchangedPositionsSharingAffectedRubrics(
            final Map<UUID, ManualBillingPosition> existingPositionsById,
            final Set<UUID> processedPositionIds,
            final Set<FeeRubric> affectedRubrics,
            final List<UpdatedPosition> snapshotPositions) {
        for (final ManualBillingPosition pos : existingPositionsById.values()) {
            if (!processedPositionIds.contains(pos.getId()) && affectedRubrics.contains(pos.getFeeRubric())) {
                snapshotPositions.add(new UpdatedPosition(pos.getFeeRubric(), pos.getCostWithVat(), pos.getCostWithVat()));
            }
        }
    }

    private void recalculateTotals(final ManualBilling manualBilling) {
        final ManualBilling recalculatedBilling = ManualBillingCalculationService.calculate(manualBilling.getManualBillingPositions());
        manualBilling.updateTotals(
                recalculatedBilling.getTotalCostNoVat(),
                recalculatedBilling.getTotalCostWithVat(),
                recalculatedBilling.getVat());
    }

    private record CorrectionPlan(
            List<PositionUpdate> positionUpdates,
            List<ManualBillingPosition> newPositions,
            PositionCorrectionSnapshot snapshot) {}

    private record PositionUpdate(
            ManualBillingPosition existingPosition,
            ManualBillingPosition recalculatedPosition) {}
}
