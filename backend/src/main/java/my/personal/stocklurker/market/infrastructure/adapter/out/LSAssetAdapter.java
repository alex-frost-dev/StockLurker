package my.personal.stocklurker.market.infrastructure.adapter.out;

import my.personal.stocklurker.asset.application.dto.AssetInfoDTO;
import my.personal.stocklurker.asset.application.mapper.AssetInfoMapper;
import my.personal.stocklurker.asset.domain.exception.AssetException;
import my.personal.stocklurker.asset.infrastructure.adapter.outbound.AssetOnlineInfo;
import my.personal.stocklurker.common.domain.utils.CurrencyUtils;
import my.personal.stocklurker.common.domain.exception.ErrorEnum;
import my.personal.stocklurker.asset.domain.model.Currency;
import my.personal.stocklurker.asset.domain.model.ISIN;
import my.personal.stocklurker.market.domain.model.Market;
import my.personal.stocklurker.market.domain.port.out.AssetPricePort;
import my.personal.stocklurker.market.application.port.in.GetMarketByCodeUseCase;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Optional;

@Component
public class LSAssetAdapter implements AssetPricePort {

    private static final Logger logger = LoggerFactory.getLogger(LSAssetAdapter.class);

    private final RestClient restClient;
    private final AssetInfoMapper mapper;
    private final GetMarketByCodeUseCase getMarketByCodeUseCase;

    private static final String LS_MARKET_CODE = "LS";

    private static final List<String> BID_SELECTORS = List.of(
            "span[field=bid]",
            ".informerhead span[field=mid]"
    );

    private static final List<String> ASK_SELECTORS = List.of(
            "span[field=ask]",
            ".informerhead span[field=mid]"
    );

    private static final ZoneId LS_ZONE_ID = ZoneId.of("Europe/Berlin");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = new DateTimeFormatterBuilder()
            .optionalStart()
            .appendPattern("dd.MM.")
            .optionalStart()
            .appendPattern("yyyy")
            .optionalEnd()
            .appendLiteral(" ")
            .optionalEnd()
            .appendPattern("HH:mm")
            .optionalStart()
            .appendPattern(":ss")
            .optionalEnd()
            .toFormatter();

    private static final String ROOT_URL = "https://www.ls-tc.de";
    private static final String INSTRUMENT_PATH = "/_rpc/json/.lstc/instrument";
    private static final String SEARCH_PATH = "/search/main";
    private static final String ASSET_PATH = "/en/stock/";

    public LSAssetAdapter(@Qualifier("scraperRestClient") RestClient restClient, AssetInfoMapper mapper, GetMarketByCodeUseCase getMarketByCodeUseCase) {
        this.restClient = restClient;
        this.mapper = mapper;
        this.getMarketByCodeUseCase = getMarketByCodeUseCase;
    }

    @Override
    public boolean supports(Market market) {
        return market != null && LS_MARKET_CODE.equalsIgnoreCase(market.getCode());
    }

    @Override
    public AssetOnlineInfo scrapAsset(ISIN isin) {
        try {
            Optional<AssetInfoDTO> optAssetInfoDto = getLSAssetInfo(isin);

            if (optAssetInfoDto.isEmpty()) {
                throw new AssetException(ErrorEnum.UNKNOWN_MARKET_RESPONSE, LS_MARKET_CODE, isin.value());
            }
            AssetInfoDTO assetInfoDto = optAssetInfoDto.get();
            String uriRequest = ROOT_URL + ASSET_PATH + assetInfoDto.getId();

            String htmlResponse = restClient.get()
                    .uri(uriRequest)
                    .retrieve()
                    .body(String.class);
            logger.info("Sent request for scrapAssetPrice: {}", uriRequest);

            Document doc = Jsoup.parse(htmlResponse);

            Element bidElement = selectFirstValidElement(doc, BID_SELECTORS);
            Element askElement = selectFirstValidElement(doc, ASK_SELECTORS);

            String rawBid = bidElement != null ? bidElement.text().trim() : "";
            String rawAsk = askElement != null ? askElement.text().trim() : "";

            Element timeElement = doc.select(".informerhead span[field=midTime]").first();
            if (timeElement == null) {
                timeElement = doc.select("span[field=midTime]").first();
            }

            String rawInstant = timeElement != null ? timeElement.text().trim() : "";

            String rawCurrencySymbol = (bidElement != null && bidElement.parent() != null)
                    ? bidElement.parent().ownText().trim()
                    : "€";

            BigDecimal bid = CurrencyUtils.parsePrice(rawBid);
            BigDecimal ask = CurrencyUtils.parsePrice(rawAsk);
            Instant instant = parseLSTimeToInstant(rawInstant);
            Currency currency = Currency.valueOfSymbol(rawCurrencySymbol);

            return new AssetOnlineInfo(
                    mapper.toAsset(assetInfoDto),
                    getMarketByCodeUseCase.execute(LS_MARKET_CODE),
                    instant,
                    bid,
                    ask,
                    currency
            );

        } catch (NullPointerException ex) {
            throw new AssetException(ErrorEnum.UNEXPECTED_ASSET_EXTRACTION_ERROR, isin.value());
        }
    }

    private Element selectFirstValidElement(Document doc, List<String> selectors) {
        for (String selector : selectors) {
            Element el = doc.selectFirst(selector);
            if (el != null) {
                String text = el.text().trim();
                if (!text.isEmpty() && !"-".equals(text)) {
                    return el;
                }
            }
        }
        return null;
    }

    private Optional<AssetInfoDTO> getLSAssetInfo(ISIN isin) {
        AssetInfoDTO[] jsonDto = restClient.get()
                .uri(ROOT_URL + INSTRUMENT_PATH + SEARCH_PATH, uriBuilder -> {
                    uriBuilder.queryParam("q", isin.value());
                    uriBuilder.queryParam("localeId", 1);
                    return uriBuilder.build();
                })
                .retrieve()
                .body(AssetInfoDTO[].class);

        if (jsonDto == null || jsonDto.length == 0) {
            return Optional.empty();
        }

        return Optional.of(jsonDto[0]);
    }

    private Instant parseLSTimeToInstant(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) {
            return null;
        }

        String cleanedTimeStr = timeStr.trim();
        TemporalAccessor parsed = DATE_TIME_FORMATTER.parseBest(
                cleanedTimeStr,
                LocalDateTime::from,
                LocalTime::from
        );

        if (parsed instanceof LocalDateTime localDateTime) { //  "19.09. 12:58"
            if (!parsed.isSupported(java.time.temporal.ChronoField.YEAR)) {
                localDateTime = localDateTime.withYear(LocalDate.now(LS_ZONE_ID).getYear());
            }
            return localDateTime.atZone(LS_ZONE_ID).toInstant();
        } else if (parsed instanceof LocalTime localTime) { // "12:58" o "12:58:30"
            return localTime.atDate(LocalDate.now(LS_ZONE_ID))
                    .atZone(LS_ZONE_ID)
                    .toInstant();
        }

        throw new AssetException(ErrorEnum.DATETIME_PARSE_ERROR, timeStr);
    }
}