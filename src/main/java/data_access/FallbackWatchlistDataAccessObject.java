package data_access;

import java.util.HashSet;
import java.util.Set;

import entity.Watchlist;
import use_case.save_community.WatchlistDataAccessInterface;
import use_case.shared.DataUnavailableException;

/**
 * Decorator: uses the primary store (cloud) and falls back to the backup store (file)
 * when the primary is unreachable. Owner: Shreyas.
 *
 * <p>Rules:</p>
 * <ul>
 *   <li><b>Save</b> always writes the backup first, so a save works offline. It then tries the
 *       primary; if that fails, the owner is remembered as "not synced".</li>
 *   <li><b>Load</b> asks the primary first and refreshes the backup with its copy. If the primary
 *       is unreachable, the backup copy is used. If the owner has unsynced changes from this
 *       session, the backup is the newer copy, so it is pushed to the primary instead.</li>
 * </ul>
 * <p>Both stores implement the same interface, so the interactor cannot tell this class from a
 * plain store (Liskov), and neither wrapped class had to change (Open/Closed).</p>
 *
 * <p>Known limitation: the "not synced" list lives in memory. Changes saved offline and then
 * followed by a restart are only pushed to the cloud on the next save.</p>
 */
public class FallbackWatchlistDataAccessObject implements WatchlistDataAccessInterface {

    private final WatchlistDataAccessInterface primary;
    private final WatchlistDataAccessInterface backup;
    private final Set<String> unsynced = new HashSet<>();

    /**
     * Creates the decorator.
     *
     * @param primary the preferred store, e.g. cloud
     * @param backup  the store used when the primary fails, e.g. file
     */
    public FallbackWatchlistDataAccessObject(WatchlistDataAccessInterface primary,
                                             WatchlistDataAccessInterface backup) {
        this.primary = primary;
        this.backup = backup;
    }

    @Override
    public Watchlist load(String owner) {
        if (unsynced.contains(owner)) {
            final Watchlist local = backup.load(owner);
            trySync(local);
            return local;
        }
        try {
            final Watchlist remote = primary.load(owner);
            refreshBackup(remote);
            return remote;
        }
        catch (DataUnavailableException ex) {
            return backup.load(owner);
        }
    }

    @Override
    public void save(Watchlist watchlist) {
        backup.save(watchlist);
        trySync(watchlist);
    }

    /**
     * Whether an owner has changes that have not reached the primary store yet.
     *
     * @param owner the user
     * @return true if the cloud copy is out of date
     */
    public boolean hasUnsyncedChanges(String owner) {
        return unsynced.contains(owner);
    }

    /**
     * Keeps the local copy fresh so the next offline session sees the latest list.
     * A failure here is not worth interrupting the user for: the cloud copy is still fine.
     *
     * @param remote the copy just loaded from the primary store
     */
    private void refreshBackup(Watchlist remote) {
        try {
            backup.save(remote);
        }
        catch (DataUnavailableException ex) {
            // Ignored on purpose; the next successful save will rewrite the local copy.
        }
    }

    private void trySync(Watchlist watchlist) {
        try {
            primary.save(watchlist);
            unsynced.remove(watchlist.getOwner());
        }
        catch (DataUnavailableException ex) {
            unsynced.add(watchlist.getOwner());
        }
    }
}
