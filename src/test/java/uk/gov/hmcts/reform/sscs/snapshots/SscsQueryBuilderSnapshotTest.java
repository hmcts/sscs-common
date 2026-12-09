package uk.gov.hmcts.reform.sscs.snapshots;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.sscs.snapshots.PayloadSnapshots.assertMatchesSnapshot;
import static uk.gov.hmcts.reform.sscs.snapshots.PayloadSnapshots.canonical;
import static uk.gov.hmcts.reform.sscs.snapshots.PayloadSnapshots.readTree;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.sscs.ccd.service.SscsQueryBuilder;

/**
 * Baseline for the Elasticsearch upgrade: the exact JSON each {@link SscsQueryBuilder}
 * method sends to CCD's {@code /searchCases} (callers send {@code SearchSourceBuilder.toString()}).
 * Compared after canonicalisation (key order, whitespace), so only semantic changes such as a dropped
 * {@code operator} or a changed default show up. The diff after the upgrade must be empty or explained.
 */
class SscsQueryBuilderSnapshotTest {

    private static Map<String, SearchSourceBuilder> queries() {
        Map<String, SearchSourceBuilder> q = new LinkedHashMap<>();
        q.put("findCaseBySingleField/caseReference",
              SscsQueryBuilder.findCaseBySingleField("data.caseReference", "SC001/19/00365"));
        // Quotes, backslash, apostrophe, non-ASCII and a newline: records today's escapeJava(escapeJson(..)) output.
        q.put("findCaseBySingleField/specialCharacters",
              SscsQueryBuilder.findCaseBySingleField("data.appeal.appellant.name.lastName",
                                                     "O'Brien \"Jr\" \\ Siân\n"));
        q.put("findCaseByTyaNumberQuery", SscsQueryBuilder.findCaseByTyaNumberQuery("tya123abc"));
        q.put("findCaseByTyaNumberQueryWithOtherParty",
              SscsQueryBuilder.findCaseByTyaNumberQueryWithOtherParty("tya123abc"));
        q.put("findCcdCaseByNinoAndBenefitTypeAndMrnDateQuery",
              SscsQueryBuilder.findCcdCaseByNinoAndBenefitTypeAndMrnDateQuery("AB123456C", "PIP", "2019-12-01"));
        q.put("findCaseByResponseReceivedStateAndNoDwpFurtherInfoAndLastModifiedDateQuery",
              SscsQueryBuilder
                  .findCaseByResponseReceivedStateAndNoDwpFurtherInfoAndLastModifiedDateQuery("2024-01-31"));
        return q;
    }

    @Test
    void everyQueryIsAJsonObject() {
        queries().forEach((name, builder) ->
            assertThat(readTree(builder.toString()).isObject()).as(name).isTrue());
    }

    @Test
    void queriesMatchSnapshot() {
        Map<String, JsonNode> actual = new LinkedHashMap<>();
        queries().forEach((name, builder) -> actual.put(name, readTree(builder.toString())));

        assertMatchesSnapshot("elasticsearch/sscs-query-builder.json", canonical(actual));
    }
}
