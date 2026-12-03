package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import entity.Community;
import entity.Watchlist;

/**
 * Live checks for story 1: one request per real API. Owner: Shreyas.
 *
 * <p>Skipped unless {@code NORTHWATCH_LIVE=true}. The cloud save check also needs an existing
 * account in {@code NORTHWATCH_LIVE_USER} and {@code NORTHWATCH_LIVE_PASSWORD}; it saves that
 * account's current watchlist back unchanged, so nothing is lost.</p>
 */
@EnabledIfEnvironmentVariable(named = "NORTHWATCH_LIVE", matches = "true")
class WatchlistLiveCheckTest {

    private static final String DEFAULT_USER_DATA_URL = "https://csc207-20269-vm.teach.cs.toronto.edu";

    private static CloudWatchlistDataAccessObject cloud() {
        return new CloudWatchlistDataAccessObject(ApiConfig.get("userdata.base.url").orElse(DEFAULT_USER_DATA_URL));
    }

    @Test
    void placeSearchFindsPeguisInManitoba() {
        final List<Community> places = new GeocodingDataAccessObject().searchPlaces("Peguis");
        assertFalse(places.isEmpty());
        assertTrue(places.stream().anyMatch(place -> "MB".equals(place.province())));
    }

    @Test
    void userDataServerAnswersForAnUnknownUser() {
        assertFalse(cloud().exists("northwatch-probe-" + UUID.randomUUID()));
    }

    @Test
    void cloudSaveRoundTripWithARealAccount() {
        final String user = System.getenv("NORTHWATCH_LIVE_USER");
        final String password = System.getenv("NORTHWATCH_LIVE_PASSWORD");
        assumeTrue(user != null && password != null, "set NORTHWATCH_LIVE_USER and NORTHWATCH_LIVE_PASSWORD");

        final CloudWatchlistDataAccessObject cloud = cloud();
        assertTrue(cloud.exists(user), "no account named " + user
                + " on the server; create it with the sign-in window first");
        assertTrue(cloud.passwordMatches(user, password), "the account exists but the password does not match");
        cloud.setCurrentUser(user, password);
        final Watchlist current = cloud.load(user);
        cloud.save(current);
        assertEquals(current.getCommunities(), cloud.load(user).getCommunities());
    }
}
