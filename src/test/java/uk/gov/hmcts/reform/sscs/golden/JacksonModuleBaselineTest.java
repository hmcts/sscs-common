package uk.gov.hmcts.reform.sscs.golden;

import static uk.gov.hmcts.reform.sscs.golden.GoldenFiles.assertMatchesGolden;
import static uk.gov.hmcts.reform.sscs.golden.GoldenFiles.canonical;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/**
 * Phase 0 baseline: the Jackson modules {@code findAndRegisterModules()} discovers on sscs-common's test
 * classpath, as used by {@code SscsCcdConvertService.getCaseData}. Consumers add their own modules at
 * runtime, so tribunals-case-api, case-loader and case-migration each keep their own copy of this test.
 */
class JacksonModuleBaselineTest {

    @Test
    void discoverableModulesMatchBaseline() {
        assertMatchesGolden("jackson/discoverable-modules.json",
                            canonical(MapperFingerprint.discoverableModules()));
    }

    @Test
    void findAndRegisterModulesMapperMatchesBaseline() {
        assertMatchesGolden("jackson/find-and-register-modules-mapper.json",
                            canonical(MapperFingerprint.of(new ObjectMapper().findAndRegisterModules())));
    }
}
