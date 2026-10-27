package com.cssim.web.dto;

/**
 * How a learner is doing in one subject, gathered across every lab that teaches it.
 *
 * <p>Labs are the unit of work, but a topic is what someone would actually claim to be
 * good or bad at. Two labs teach identity (passwords and MFA), so lab-by-lab figures alone
 * never answer "am I weak on identity?". This rolls them up.
 *
 * <p>A topic with no completed attempt is still reported, with {@code attempts} zero, so
 * the gaps in someone's coverage are as visible as their scores.
 */
public record TopicProgressDto(
        String topic,
        int labCount,
        int attempts,
        int bestScore,
        int maxScore,
        int percentage,
        String band) {
}
