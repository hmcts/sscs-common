package uk.gov.hmcts.reform.sscs.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Fails application start-up if the classpath reference data (RPCs, venues, AIR lookup) did not load.
 *
 * <p>The loaders catch and log their own errors, and their {@code @PostConstruct} methods are skipped entirely if
 * the annotation is not honoured (Spring Framework 7 ignores {@code javax.annotation.PostConstruct}). Either way
 * the app would start with empty maps and silently mis-route cases. Runs after all singletons are created and only
 * checks the loaders that exist in the context.
 *
 * <p>By default it logs an error. Applications set {@code sscs.reference-data.fail-fast=true} to fail start-up
 * instead. It is opt-in so that consumer tests which replace the loaders with mocks (empty maps) keep working.
 */
@Component
@Slf4j
public class ReferenceDataReadinessCheck implements SmartInitializingSingleton {

    private final ObjectProvider<RegionalProcessingCenterService> regionalProcessingCenterService;
    private final ObjectProvider<VenueDataLoader> venueDataLoader;
    private final ObjectProvider<AirLookupService> airLookupService;
    private final boolean failFast;

    public ReferenceDataReadinessCheck(ObjectProvider<RegionalProcessingCenterService> regionalProcessingCenterService,
                                       ObjectProvider<VenueDataLoader> venueDataLoader,
                                       ObjectProvider<AirLookupService> airLookupService,
                                       @Value("${sscs.reference-data.fail-fast:false}") boolean failFast) {
        this.regionalProcessingCenterService = regionalProcessingCenterService;
        this.venueDataLoader = venueDataLoader;
        this.airLookupService = airLookupService;
        this.failFast = failFast;
    }

    @Override
    public void afterSingletonsInstantiated() {
        List<String> missing = new ArrayList<>();
        regionalProcessingCenterService.ifAvailable(rpc -> {
            check(missing, "RegionalProcessingCenterService.regionalProcessingCenterMap",
                  rpc.getRegionalProcessingCenterMap());
            check(missing, "RegionalProcessingCenterService.sccodeRegionalProcessingCentermap",
                  rpc.getSccodeRegionalProcessingCentermap());
        });
        venueDataLoader.ifAvailable(venues ->
            check(missing, "VenueDataLoader.venueDetailsMap", venues.getVenueDetailsMap()));
        airLookupService.ifAvailable(air ->
            check(missing, "AirLookupService.lookupRegionalCentreByPostcode", air.getLookupRegionalCentreByPostcode()));

        if (missing.isEmpty()) {
            log.info("Reference data loaded");
            return;
        }
        String message = "Reference data not loaded: " + String.join(", ", missing);
        if (failFast) {
            throw new IllegalStateException(message);
        }
        log.error(message);
    }

    private static void check(List<String> missing, String name, Map<?, ?> data) {
        if (data == null || data.isEmpty()) {
            missing.add(name);
        }
    }
}
