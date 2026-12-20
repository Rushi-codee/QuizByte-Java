package com.example.quizbyte.data.question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class SeenQuestionSelector {

    public static final class SelectionResult {
        private final List<Question> selected;
        private final Set<String> updatedSeenIds;
        private final boolean resetOccurred;

        public SelectionResult(List<Question> selected,
                               Set<String> updatedSeenIds,
                               boolean resetOccurred) {
            this.selected = Collections.unmodifiableList(selected);
            this.updatedSeenIds = Collections.unmodifiableSet(updatedSeenIds);
            this.resetOccurred = resetOccurred;
        }

        public List<Question> getSelected() {
            return selected;
        }

        public Set<String> getUpdatedSeenIds() {
            return updatedSeenIds;
        }

        public boolean isResetOccurred() {
            return resetOccurred;
        }
    }

    private SeenQuestionSelector() {
    }

    public static SelectionResult select(List<Question> pool,
                                         Set<String> seenIds,
                                         int count,
                                         Random random) {
        if (pool == null || pool.isEmpty() || count <= 0) {
            return new SelectionResult(
                    Collections.emptyList(),
                    seenIds != null ? new HashSet<>(seenIds) : Collections.emptySet(),
                    false
            );
        }

        Set<String> safeSeen = seenIds != null ? seenIds : Collections.emptySet();
        Random rng = random != null ? random : new Random();

        List<Question> unseen = new ArrayList<>();
        List<Question> seen = new ArrayList<>();
        for (Question q : pool) {
            if (safeSeen.contains(q.getId())) {
                seen.add(q);
            } else {
                unseen.add(q);
            }
        }

        Collections.shuffle(unseen, rng);
        Collections.shuffle(seen, rng);

        int target = Math.min(count, pool.size());
        List<Question> picked = new ArrayList<>(target);
        boolean resetOccurred = unseen.size() < target;

        for (int i = 0; i < unseen.size() && picked.size() < target; i++) {
            picked.add(unseen.get(i).withShuffledOptions(rng));
        }
        for (int i = 0; i < seen.size() && picked.size() < target; i++) {
            picked.add(seen.get(i).withShuffledOptions(rng));
        }

        Collections.shuffle(picked, rng);

        Set<String> nextSeen;
        if (resetOccurred) {
            nextSeen = new HashSet<>();
        } else {
            nextSeen = new HashSet<>(safeSeen);
            for (Question q : picked) {
                nextSeen.add(q.getId());
            }
        }

        return new SelectionResult(picked, nextSeen, resetOccurred);
    }
}
