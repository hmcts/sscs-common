package uk.gov.hmcts.reform.sscs.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;

class ReferenceDataReadinessCheckTest {

    private static ReferenceDataReadinessCheck check(boolean failFast, Object... loaders) {
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        for (Object loader : loaders) {
            beans.registerSingleton(loader.getClass().getName() + "#" + System.identityHashCode(loader), loader);
        }
        return new ReferenceDataReadinessCheck(beans.getBeanProvider(RegionalProcessingCenterService.class),
                                               beans.getBeanProvider(VenueDataLoader.class),
                                               beans.getBeanProvider(AirLookupService.class),
                                               failFast);
    }

    private static VenueDataLoader venues(Map<String, VenueDetails> data) {
        VenueDataLoader loader = mock(VenueDataLoader.class);
        when(loader.getVenueDetailsMap()).thenReturn(data);
        return loader;
    }

    private static AirLookupService air(Map<String, String> data) {
        AirLookupService loader = mock(AirLookupService.class);
        when(loader.getLookupRegionalCentreByPostcode()).thenReturn(data);
        return loader;
    }

    @Test
    void failsStartupNamingEveryLoaderThatIsEmptyOrNotInitialised() {
        ReferenceDataReadinessCheck check = check(true, venues(Map.of()), air(null));

        assertThatThrownBy(check::afterSingletonsInstantiated)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("VenueDataLoader.venueDetailsMap")
            .hasMessageContaining("AirLookupService.lookupRegionalCentreByPostcode");
    }

    @Test
    void passesWhenLoadedData() {
        ReferenceDataReadinessCheck check = check(true, venues(Map.of("1", VenueDetails.builder().build())),
                                                  air(Map.of("b1", "Birmingham")));

        assertThatCode(check::afterSingletonsInstantiated).doesNotThrowAnyException();
    }

    @Test
    void onlyLogsWhenFailFastIsOff() {
        ReferenceDataReadinessCheck check = check(false, venues(Map.of()));

        assertThatCode(check::afterSingletonsInstantiated).doesNotThrowAnyException();
    }

    @Test
    void ignoresLoadersThatAreNotInTheContext() {
        assertThatCode(check(true)::afterSingletonsInstantiated).doesNotThrowAnyException();
    }

    /**
     * The real loaders in a real Spring context: proves the {@code @PostConstruct} methods run with the Spring
     * version on the classpath. With {@code javax.annotation.PostConstruct} this fails on Spring Framework 7.
     */
    @Test
    void realLoadersAreInitialisedBySpring() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(
            AirLookupService.class, RegionalProcessingCenterService.class, VenueDataLoader.class,
            ReferenceDataReadinessCheck.class)) {

            assertThat(context.getBean(RegionalProcessingCenterService.class).getRegionalProcessingCenterMap())
                .isNotEmpty();
            assertThat(context.getBean(VenueDataLoader.class).getVenueDetailsMap()).isNotEmpty();
            assertThat(context.getBean(AirLookupService.class).getLookupRegionalCentreByPostcode()).isNotEmpty();
        }
    }
}
