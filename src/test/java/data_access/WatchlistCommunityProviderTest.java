package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.Watchlist;
import use_case.shared.CommunityProvider;

/**
 * Tests the adapter that lets stories 2-4 read the watchlist (integration). Owner: Shreyas.
 * Uses the real file store in a temporary folder, so it checks what the other tabs really see.
 */
class WatchlistCommunityProviderTest {

    private final Community peguis = new Community("peguis-fn-mb", "Peguis First Nation", "MB", 51.33, -97.57);
    private final Community jasper = new Community("jasper-ab", "Jasper", "AB", 52.87, -118.08);

    private FileWatchlistDataAccessObject newStore() throws IOException {
        return new FileWatchlistDataAccessObject(Files.createTempDirectory("northwatch-provider").resolve("w.json"));
    }

    @Test
    void otherStoriesSeeTheSavedCommunitiesInOrder() throws IOException {
        final FileWatchlistDataAccessObject store = newStore();
        final Watchlist watchlist = new Watchlist("shreyas");
        watchlist.add(peguis);
        watchlist.add(jasper);
        store.save(watchlist);

        final CommunityProvider provider = new WatchlistCommunityProvider(store, "shreyas");
        assertEquals(List.of(peguis, jasper), provider.getCommunities());
        assertEquals(jasper, provider.findById("jasper-ab").orElseThrow());
        assertTrue(provider.findById("nowhere").isEmpty());
    }

    @Test
    void changesShowUpWithoutRestarting() throws IOException {
        final FileWatchlistDataAccessObject store = newStore();
        final CommunityProvider provider = new WatchlistCommunityProvider(store, "shreyas");
        assertTrue(provider.getCommunities().isEmpty());

        final Watchlist watchlist = new Watchlist("shreyas");
        watchlist.add(peguis);
        store.save(watchlist);
        assertEquals(List.of(peguis), provider.getCommunities());
    }

    @Test
    void onlyTheSignedInUsersWatchlistIsUsed() throws IOException {
        final FileWatchlistDataAccessObject store = newStore();
        final Watchlist other = new Watchlist("lucas");
        other.add(jasper);
        store.save(other);
        assertTrue(new WatchlistCommunityProvider(store, "shreyas").getCommunities().isEmpty());
    }
}
