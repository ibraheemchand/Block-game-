package io.github.ibraheemchand.slabwork.engine;

/**
 * What one move did, so that the view can animate it without re-deriving rules.
 *
 * @param clearedMask filled cells removed by this move
 * @param clearedColors colour of each cell before clearing, indexed row * 8 + col, -1 if untouched
 * @param clearedGems gems collected
 */
public record MoveResult(int points, int lines, int streak, long placedMask, long clearedMask,
                         byte[] clearedColors, long clearedGems, boolean perfect, boolean newHand,
                         double secondsGained) {}
