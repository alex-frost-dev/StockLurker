package my.personal.stocklurker.market.infrastructure.persistence.mapper;

import my.personal.stocklurker.market.domain.model.Market;
import my.personal.stocklurker.market.infrastructure.persistence.entity.MarketEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MarketEntityMapper {

    Market toDomain(MarketEntity entity);

    MarketEntity toEntity(Market domain);
}