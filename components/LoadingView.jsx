import { ActivityIndicator, StyleSheet, View } from 'react-native';
import { AppText } from './AppText';
import { useTheme } from '../context/ThemeContext';
import { useLanguage } from '../context/LanguageContext';
import { scaleDensityStyle } from '../lib/density';
export default function LoadingView({ label }) { const { theme, density } = useTheme(); const { t } = useLanguage(); return <View style={scaleDensityStyle(styles.wrap, density)}><ActivityIndicator color={theme.primary} size="large" /><AppText muted>{label || t.loading}</AppText></View>; }
const styles=StyleSheet.create({wrap:{flex:1,alignItems:'center',justifyContent:'center',gap:14}});
