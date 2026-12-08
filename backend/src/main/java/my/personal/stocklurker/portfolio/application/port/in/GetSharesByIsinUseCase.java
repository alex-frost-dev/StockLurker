package my.personal.stocklurker.portfolio.application.port.in;

import my.personal.stocklurker.asset.domain.model.ISIN;

import java.math.BigDecimal;

public interface GetSharesByIsinUseCase {

    BigDecimal execute(ISIN isin);
}
