package my.personal.stocklurker.transaction.application.port.in;

import my.personal.stocklurker.transaction.domain.model.AssetTransaction;

import java.util.UUID;

public interface GetAssetTransactionUseCase {

    AssetTransaction execute(UUID id);

}
