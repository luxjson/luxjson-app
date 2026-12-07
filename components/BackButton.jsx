import { Pressable, StyleSheet } from 'react-native';
import { MaterialIcons } from '@react-native-vector-icons/material-icons/static';
import { useRouter } from 'expo-router';
import { AppText } from './AppText';
import { useTheme } from '../context/ThemeContext';
import { useLanguage } from '../context/LanguageContext';
import { scaleDensityStyle } from '../lib/density';

export default function BackButton({ label, fallback = '/' }) {
  const router = useRouter();
  const { theme, density } = useTheme();
  const { t } = useLanguage();

  const goBack = () => {
    if (router.canGoBack()) router.back();
    else router.replace(fallback);
  };

  return (
    <Pressable
      onPress={goBack}
      accessibilityRole="button"
      accessibilityLabel={label || t.back}
      style={({ pressed }) => [
        scaleDensityStyle(styles.button, density),
        { backgroundColor: theme.surfaceVariant },
        pressed && styles.pressed,
      ]}
    >
      <MaterialIcons name="arrow-back" size={20} color={theme.onSurface} />
      <AppText style={{ color: theme.onSurface, fontWeight: '700' }}>
        {label || t.back}
      </AppText>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  button: {
    alignSelf: 'flex-start',
    minHeight: 44,
    paddingHorizontal: 16,
    borderRadius: 22,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    marginBottom: 10,
  },
  pressed: { opacity: 0.72, transform: [{ scale: 0.98 }] },
});
