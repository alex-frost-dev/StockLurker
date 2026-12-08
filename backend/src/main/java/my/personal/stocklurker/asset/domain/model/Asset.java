package my.personal.stocklurker.asset.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class Asset {

    public ISIN isin;

    public String name;

    public String description;
}
