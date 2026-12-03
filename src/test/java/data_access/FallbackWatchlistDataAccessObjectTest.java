package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.Watchlist;
import use_case.save_community.WatchlistDataAccessInterface;
import use_case.shared.DataUnavailableException;

/**
 * Tests the offline fallback decorator with two in-memory stores standing in for the cloud
 * and the file. Owner: Shreyas.
 */
class FallbackWatchlistDataAccessObjectTest {

    private static final String OWNER = "shreyas";

    private final Community peguis = new Community("peguis-fn-mb", "Peguis First Nation", "MB", 51.33, -97.57);
    private final Community jasper = new Community("jasper-ab", "Jasper", "AB", 52.87, -118.08);

    private final InMemoryStore cloud = new InMemoryStore();
    private final InMemoryStore file = new InMemoryStore();
    private final FallbackWatchlistDataAccessObject store = new FallbackWatchlistDataAccessObject(cloud, file);

    private Watchlist watchlistOf(Community... communities) {
        final Watchlist watchlist = new Watchlist(OWNER);
        for (Community community : communities) {
            watchlist.add(community);
        }
        return watchlist;
    }

    // ---------------- online ----------------

    @Test
    void saveWritesBothStoresWhenOnline() {
        store.save(watchlistOf(peguis));
        assertEquals(List.of(peguis), cloud.load(OWNER).getCommunities());
        assertEquals(List.of(peguis), file.load(OWNER).getCommunities());
        assertFalse(store.hasUnsyncedChanges(OWNER));
    }

    @Test
    void loadPrefersCloudAndRefreshesFile() {
        cloud.save(watchlistOf(peguis, jasper));
        file.save(watchlistOf(peguis));
        assertEquals(List.of(peguis, jasper), store.load(OWNER).getCommunities());
        assertEquals(List.of(peguis, jasper), file.load(OWNER).getCommunities());
    }

    @Test
    void fileProblemWhileRefreshingIsIgnored() {
        cloud.save(watchlistOf(jasper));
        file.failSave = true;
        assertEquals(List.of(jasper), store.load(OWNER).getCommunities());
    }

    // ---------------- offline ----------------

    @Test
    void loadUsesFileWhenCloudIsDown() {
        file.save(watchlistOf(peguis));
        cloud.offline = true;
        assertEquals(List.of(peguis), store.load(OWNER).getCommunities());
    }

    @Test
    void saveWorksOfflineAndIsRememberedAsUnsynced() {
        cloud.offline = true;
        store.save(watchlistOf(peguis));
        assertEquals(List.of(peguis), file.load(OWNER).getCommunities());
        assertTrue(store.hasUnsyncedChanges(OWNER));
    }

    @Test
    void offlineChangesReachTheCloudOnTheNextSave() {
        cloud.offline = true;
        store.save(watchlistOf(peguis));
        cloud.offline = false;
        store.save(watchlistOf(peguis, jasper));
        assertEquals(List.of(peguis, jasper), cloud.load(OWNER).getCommunities());
        assertFalse(store.hasUnsyncedChanges(OWNER));
    }

    @Test
    void loadAfterOfflineSaveKeepsTheNewerLocalCopyAndPushesIt() {
        cloud.save(watchlistOf(jasper));
        cloud.offline = true;
        store.save(watchlistOf(peguis));
        cloud.offline = false;

        // The cloud still has the old list; the local copy is newer and must win.
        assertEquals(List.of(peguis), store.load(OWNER).getCommunities());
        assertEquals(List.of(peguis), cloud.load(OWNER).getCommunities());
        assertFalse(store.hasUnsyncedChanges(OWNER));
    }

    @Test
    void bothStoresDownIsReportedToTheCaller() {
        cloud.offline = true;
        file.failSave = true;
        assertThrows(DataUnavailableException.class, () -> store.save(watchlistOf(peguis)));
    }

    /**
     * A store kept in a map, which can be told to fail like an offline server or a full disk.
     */
    private static final class InMemoryStore implements WatchlistDataAccessInterface {

        private final Map<String, List<Community>> saved = new HashMap<>();
        private boolean offline;
        private boolean failSave;

        @Override
        public Watchlist load(String owner) {
            if (offline) {
                throw new DataUnavailableException("offline");
            }
            final Watchlist watchlist = new Watchlist(owner);
            saved.getOrDefault(owner, List.of()).forEach(watchlist::add);
            return watchlist;
        }

        @Override
        public void save(Watchlist watchlist) {
            if (offline || failSave) {
                throw new DataUnavailableException("cannot save");
            }
            saved.put(watchlist.getOwner(), List.copyOf(watchlist.getCommunities()));
        }
    }
}
