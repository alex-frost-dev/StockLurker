package my.personal.stocklurker.transaction.application.service;

import lombok.RequiredArgsConstructor;
import my.personal.stocklurker.common.domain.exception.ErrorEnum;
import my.personal.stocklurker.transaction.application.port.in.GetAssetTransactionUseCase;
import my.personal.stocklurker.transaction.domain.exception.AssetTransactionException;
import my.personal.stocklurker.transaction.domain.model.AssetTransaction;
import my.personal.stocklurker.transaction.domain.port.out.AssetTransactionPort;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GetAssetTransactionService implements GetAssetTransactionUseCase {

    private final AssetTransactionPort assetTransactionPort;

    @Override
    public AssetTransaction execute(UUID id) {
        return assetTransactionPort.findById(id)
                .orElseThrow(() -> new AssetTransactionException(ErrorEnum.TRANSACTION_NOT_FOUND, id.toString()));
    }
}
