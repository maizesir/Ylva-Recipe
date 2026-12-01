package com.ylva.recipe.trait;

import java.util.List;

/**
 * 同属性多条带名词条合并时的名称选取。
 *
 * <p>按「候选等级与合并后等级的差距」取最近的一条：
 * 例如候选为 -5（亵渎）、3（爆浆口感）、10（夏娃），
 * 合并等级 13 时选夏娃，5 时选爆浆口感，-5 时选亵渎。</p>
 */
public final class TraitLabels {
    public record Candidate(int level, String label) {
    }

    private TraitLabels() {
    }

    public static String pick(List<Candidate> candidates, int total) {
        if (candidates == null || candidates.isEmpty()) {
            return "";
        }
        Candidate best = candidates.get(0);
        int bestDistance = Math.abs(best.level() - total);
        for (Candidate candidate : candidates) {
            int distance = Math.abs(candidate.level() - total);
            if (distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best.label();
    }
}
