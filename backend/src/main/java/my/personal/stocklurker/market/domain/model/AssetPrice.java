package my.personal.stocklurker.market.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import my.personal.stocklurker.asset.domain.model.Asset;
import my.personal.stocklurker.asset.domain.model.Currency;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
public class AssetPrice {

    public Asset asset;

    public Market market;

    public Instant dateTime;

    public BigDecimal bid;

    public BigDecimal ask;

    public Currency currency;
}
