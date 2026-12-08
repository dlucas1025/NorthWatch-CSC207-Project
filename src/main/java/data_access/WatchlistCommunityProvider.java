package data_access;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entity.Community;
import use_case.save_community.WatchlistDataAccessInterface;
import use_case.shared.CommunityProvider;
import use_case.shared.DataUnavailableException;

/**
 * Adapter that lets stories 2-4 read the signed-in user's watchlist through {@link CommunityProvider}.
 * Owner: Shreyas.
 *
 * <p>Watchlist communities come first. The fallback provider's communities follow, so the demo
 * places stay available before anything is saved, and if the watchlist cannot be read.</p>
 */
public class WatchlistCommunityProvider implements CommunityProvider {

    private final WatchlistDataAccessInterface store;
    private final String owner;
    private final CommunityProvider fallback;

    /**
     * Creates the adapter.
     *
     * @param store where the watchlist is kept
     * @param owner the signed-in user
     * @param fallback communities offered after the watchlist's own, such as the demo places
     */
    public WatchlistCommunityProvider(WatchlistDataAccessInterface store, String owner,
                                      CommunityProvider fallback) {
        this.store = store;
        this.owner = owner;
        this.fallback = fallback;
    }

    @Override
    public List<Community> getCommunities() {
        return merge(watchlistCommunities(), fallback.getCommunities());
    }

    /**
     * Finds a community by its id, or by the label the drop-downs show for it.
     *
     * @param key an id such as {@code peguis-fn-mb}, or a label such as {@code "Peguis First Nation, MB"}
     * @return the community, or empty if neither matches
     */
    @Override
    public Optional<Community> findById(String key) {
        final List<Community> all = getCommunities();
        final Optional<Community> byId = all.stream().filter(community -> community.id().equals(key)).findFirst();
        if (byId.isPresent()) {
            return byId;
        }
        final int index = labels(all).indexOf(key);
        if (index < 0) {
            return Optional.empty();
        }
        return Optional.of(all.get(index));
    }

    /**
     * Joins two lists of communities, keeping the first list's order. A community from the second list
     * is left out when one with the same id, or the same name and province, is already there.
     *
     * @param first communities shown first
     * @param second communities added after them
     * @return the joined list
     */
    public static List<Community> merge(List<Community> first, List<Community> second) {
        final List<Community> all = new ArrayList<>(first);
        for (Community community : second) {
            final boolean present = all.stream().anyMatch(other -> other.id().equals(community.id())
                    || label(other).equalsIgnoreCase(label(community)));
            if (!present) {
                all.add(community);
            }
        }
        return all;
    }

    /**
     * The names people see in the drop-downs, in the same order as the communities: the name as saved
     * (including a rename) and the province. Repeated names get the id added so each one is unique.
     *
     * @param communities the communities to label
     * @return one label per community
     */
    public static List<String> labels(List<Community> communities) {
        final List<String> labels = new ArrayList<>();
        for (Community community : communities) {
            final String base = label(community);
            final long sameName = communities.stream().filter(other -> label(other).equals(base)).count();
            if (sameName > 1) {
                labels.add(base + " (" + community.id() + ")");
            } else {
                labels.add(base);
            }
        }
        return labels;
    }

    private static String label(Community community) {
        if (community.province() == null || community.province().isBlank()) {
            return community.name();
        }
        return community.name() + ", " + community.province();
    }

    private List<Community> watchlistCommunities() {
        List<Community> result;
        try {
            result = store.load(owner).getCommunities();
        } catch (DataUnavailableException ex) {
            result = List.of();
        }
        return result;
    }
}
