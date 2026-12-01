package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

public interface SynchronizeBusinessPartnersUseCase {

    void synchronizeOne(String businessPartnerId);

    void synchronizeAll();
}
