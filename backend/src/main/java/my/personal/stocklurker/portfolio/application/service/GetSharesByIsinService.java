package my.personal.stocklurker.portfolio.application.service;

import lombok.RequiredArgsConstructor;
import my.personal.stocklurker.asset.domain.model.ISIN;
import my.personal.stocklurker.common.domain.exception.ErrorEnum;
import my.personal.stocklurker.portfolio.application.port.in.GetSharesByIsinUseCase;
import my.personal.stocklurker.portfolio.domain.exception.PortfolioException;
import my.personal.stocklurker.portfolio.domain.model.PortfolioPosition;
import my.personal.stocklurker.portfolio.domain.port.out.PortfolioPositionPort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class GetSharesByIsinService implements GetSharesByIsinUseCase {

    private final PortfolioPositionPort portfolioPositionPort;

    @Override
    public BigDecimal execute(ISIN isin) {
        return portfolioPositionPort.findByISIN(isin).map(PortfolioPosition::getShares)
                .orElseThrow(() -> new PortfolioException(ErrorEnum.PORTFOLIO_ASSET_NOT_FOUND, isin.value()));
    }
}
