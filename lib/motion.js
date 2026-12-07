export function shouldAnimateMotion(
  animationsEnabled,
  reduceMotionEnabled,
  animationPreferenceReady = true,
) {
  return (
    animationPreferenceReady === true &&
    animationsEnabled === true &&
    reduceMotionEnabled === false
  );
}

export function getModalAnimationType(
  animationsEnabled,
  reduceMotionEnabled,
  preferredAnimation = 'fade',
  animationPreferenceReady = true,
) {
  return shouldAnimateMotion(animationsEnabled, reduceMotionEnabled, animationPreferenceReady)
    ? preferredAnimation
    : 'none';
}
