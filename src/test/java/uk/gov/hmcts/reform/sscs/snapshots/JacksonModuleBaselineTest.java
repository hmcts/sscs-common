package uk.gov.hmcts.reform.sscs.snapshots;

import static uk.gov.hmcts.reform.sscs.snapshots.PayloadSnapshots.assertMatchesSnapshot;
import static uk.gov.hmcts.reform.sscs.snapshots.PayloadSnapshots.canonical;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/**
 * Jackson 2 baseline: the Jackson modules {@code findAndRegisterModules()} discovers on sscs-common's test
 * classpath, as used by {@code SscsCcdConvertService.getCaseData}. Consumers add their own modules at runtime.
 */
class JacksonModuleBaselineTest {

    @Test
    void discoverableModulesMatchBaseline() {
        assertMatchesSnapshot("jackson/discoverable-modules.json",
                            canonical(MapperFingerprint.discoverableModules()));
    }

    @Test
    void findAndRegisterModulesMapperMatchesBaseline() {
        assertMatchesSnapshot("jackson/find-and-register-modules-mapper.json",
                            canonical(MapperFingerprint.of(new ObjectMapper().findAndRegisterModules())));
    }
}
