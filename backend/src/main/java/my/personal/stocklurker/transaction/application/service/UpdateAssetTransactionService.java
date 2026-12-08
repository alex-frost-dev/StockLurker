package my.personal.stocklurker.transaction.application.service;

import lombok.RequiredArgsConstructor;
import my.personal.stocklurker.asset.application.port.in.FindAssetByIsinUseCase;
import my.personal.stocklurker.asset.domain.model.Asset;
import my.personal.stocklurker.common.domain.exception.ErrorEnum;
import my.personal.stocklurker.portfolio.application.port.in.GetSharesByIsinUseCase;
import my.personal.stocklurker.transaction.application.port.in.GetAssetTransactionUseCase;
import my.personal.stocklurker.transaction.application.port.in.UpdateAssetTransactionUseCase;
import my.personal.stocklurker.transaction.domain.exception.AssetTransactionException;
import my.personal.stocklurker.transaction.domain.model.AssetTransaction;
import my.personal.stocklurker.transaction.domain.port.out.AssetTransactionPort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UpdateAssetTransactionService implements UpdateAssetTransactionUseCase {

    private final AssetTransactionPort assetTransactionPort;
    private final GetSharesByIsinUseCase getSharesByIsinUseCase;
    private final FindAssetByIsinUseCase findAssetByIsinUseCase;
    private final GetAssetTransactionUseCase getAssetTransactionUseCase;

    @Override
    public AssetTransaction execute(AssetTransaction dto) {
        if (dto.getTransactionType().isSell()) {
            checkIfSellIsPossible(dto);
        }
        return assetTransactionPort.update(dto);
    }

    private void checkIfSellIsPossible(AssetTransaction dto) {
        Optional<Asset> assetOpt = findAssetByIsinUseCase.execute(dto.getAsset().getIsin());
        if (assetOpt.isEmpty()) {
            throw new AssetTransactionException(ErrorEnum.TRANSACTION_NOT_FOUND, dto.getId().toString());
        }
        Asset asset = assetOpt.get();
        BigDecimal currentShares = getSharesByIsinUseCase.execute(asset.getIsin());


        AssetTransaction oldTransaction = getAssetTransactionUseCase.execute(dto.getId());
        BigDecimal oldTransactionShares = oldTransaction.getTransactionType().isBuy() ?
                oldTransaction.getShares() : oldTransaction.getShares().negate();
        BigDecimal newTransactionShares = dto.getTransactionType().isBuy() ?
                dto.getShares() : dto.getShares().negate();


        if (currentShares.subtract(oldTransactionShares).add(newTransactionShares).compareTo(BigDecimal.ZERO) < 0) {
            throw new AssetTransactionException(ErrorEnum.NOT_ENOUGH_SHARES_TO_SELL, dto.getAsset().getIsin().value());
        }
    }
}
