package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.Watchlist;
import use_case.save_community.WatchlistDataAccessInterface;
import use_case.shared.DataUnavailableException;

/**
 * Unit tests for {@link WatchlistCommunityProvider}: the watchlist comes first, the demo places follow.
 */
class WatchlistCommunityProviderTest {

    private static final String OWNER = "coord1";

    private final Community thompson = new Community("thompson-mb-6165406", "Thompson", "MB", 55.74, -97.86);
    private final Community jasper = new Community("jasper-ab", "Jasper", "AB", 52.87, -118.08);

    @Test
    void listsWatchlistFirstThenDemoPlacesWithoutRepeats() {
        final Watchlist watchlist = new Watchlist(OWNER);
        watchlist.add(thompson);
        watchlist.add(jasper);
        final WatchlistCommunityProvider provider =
                new WatchlistCommunityProvider(storeWith(watchlist), OWNER, new DemoCommunityProvider());

        final List<String> ids = provider.getCommunities().stream().map(Community::id).toList();

        assertEquals(List.of("thompson-mb-6165406", "jasper-ab", "peguis-fn-mb"), ids);
    }

    @Test
    void findsSavedAndDemoCommunities() {
        final Watchlist watchlist = new Watchlist(OWNER);
        watchlist.add(thompson);
        final WatchlistCommunityProvider provider =
                new WatchlistCommunityProvider(storeWith(watchlist), OWNER, new DemoCommunityProvider());

        assertEquals(thompson, provider.findById("thompson-mb-6165406").orElseThrow());
        assertTrue(provider.findById("peguis-fn-mb").isPresent());
        assertTrue(provider.findById("nowhere").isEmpty());
    }

    @Test
    void labelsShowTheSavedNameAndProvince() {
        final Watchlist watchlist = new Watchlist(OWNER);
        watchlist.add(thompson);
        watchlist.rename("thompson-mb-6165406", "Home base");
        final List<Community> all = WatchlistCommunityProvider.merge(
                watchlist.getCommunities(), new DemoCommunityProvider().getCommunities());

        assertEquals(List.of("Home base, MB", "Peguis First Nation, MB", "Jasper, AB"),
                WatchlistCommunityProvider.labels(all));
    }

    @Test
    void findsACommunityByItsLabel() {
        final Watchlist watchlist = new Watchlist(OWNER);
        watchlist.add(thompson);
        watchlist.rename("thompson-mb-6165406", "Home base");
        final WatchlistCommunityProvider provider =
                new WatchlistCommunityProvider(storeWith(watchlist), OWNER, new DemoCommunityProvider());

        assertEquals("thompson-mb-6165406", provider.findById("Home base, MB").orElseThrow().id());
        assertEquals("peguis-fn-mb", provider.findById("Peguis First Nation, MB").orElseThrow().id());
    }

    @Test
    void addsTheIdWhenTwoLabelsWouldMatch() {
        final Community other = new Community("thompson-mb-9", "Thompson", "MB", 55.0, -97.0);

        assertEquals(List.of("Thompson, MB (thompson-mb-6165406)", "Thompson, MB (thompson-mb-9)"),
                WatchlistCommunityProvider.labels(List.of(thompson, other)));
    }

    @Test
    void offersDemoPlacesWhenTheWatchlistCannotBeRead() {
        final WatchlistDataAccessInterface broken = new WatchlistDataAccessInterface() {
            @Override
            public Watchlist load(String owner) {
                throw new DataUnavailableException("offline");
            }

            @Override
            public void save(Watchlist watchlist) {
                throw new DataUnavailableException("offline");
            }
        };
        final WatchlistCommunityProvider provider =
                new WatchlistCommunityProvider(broken, OWNER, new DemoCommunityProvider());

        assertEquals(2, provider.getCommunities().size());
    }

    private static WatchlistDataAccessInterface storeWith(Watchlist watchlist) {
        return new WatchlistDataAccessInterface() {
            @Override
            public Watchlist load(String owner) {
                return watchlist;
            }

            @Override
            public void save(Watchlist saved) {
                // Not needed by these tests.
            }
        };
    }
}
