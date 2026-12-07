export function shouldAnimateMotion(animationsEnabled, reduceMotionEnabled) {
  return animationsEnabled === true && reduceMotionEnabled === false;
}

export function getModalAnimationType(
  animationsEnabled,
  reduceMotionEnabled,
  preferredAnimation = 'fade',
) {
  return shouldAnimateMotion(animationsEnabled, reduceMotionEnabled)
    ? preferredAnimation
    : 'none';
}
