import { Text } from 'react-native';
import { useTheme } from '../context/ThemeContext';
import { scaleDensityStyle } from '../lib/density';

export function AppText({ style, muted = false, ...props }) {
  const { theme, density } = useTheme();
  const resolvedStyle = scaleDensityStyle([
    { color: muted ? theme.onSurfaceVariant : theme.onSurface, fontFamily: 'LuxFirsNeue' },
    style,
  ], density);

  return <Text {...props} style={resolvedStyle} />;
}

export function DisplayText({ style, ...props }) {
  const { theme, density } = useTheme();
  const resolvedStyle = scaleDensityStyle([
    { color: theme.onSurface, fontFamily: 'LuxFirsNeue' },
    style,
  ], density);

  return <Text {...props} style={resolvedStyle} />;
}
