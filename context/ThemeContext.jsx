import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { AccessibilityInfo, useColorScheme } from 'react-native';
import { useMaterial3Theme } from '@pchmn/expo-material3-theme';
import { luxDark, luxLight } from '../constants/theme';
import { getItem, setItem } from '../lib/storage';

const ThemeContext = createContext(null);

const accents = {
  blue: "#1434CB",
  violet: "#7C4DFF",
  cyan: "#00A6C7",
  pink: "#E84A8A",
  green: "#22A06B",
  orange: "#F59E0B",
};

export function ThemeProvider({ children }) {
  const systemScheme = useColorScheme() || 'light';
  const [mode, setMode] = useState('system');
  const [materialYou, setMaterialYou] = useState(false);
  const [accent, setAccent] = useState('blue');
  const [navStyle, setNavStyle] = useState('classic');
  const [density, setDensity] = useState('comfortable');
  const [animations, setAnimations] = useState(true);
  const [animationPreferenceReady, setAnimationPreferenceReady] = useState(false);
  const [reduceMotionEnabled, setReduceMotionEnabled] = useState(null);
  const { theme: dynamicTheme } = useMaterial3Theme({ fallbackSourceColor: accents.blue });

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [savedMode, savedMaterial, savedAccent, savedNav, savedDensity, savedAnimations] = await Promise.all([
          getItem('lux-theme-mode'), getItem('lux-material-you'), getItem('lux-accent'), getItem('lux-nav-style'), getItem('lux-density'), getItem('lux-animations')
        ]);
        if (!active) return;
        if (['system', 'light', 'dark'].includes(savedMode)) setMode(savedMode);
        if (savedMaterial === 'true' || savedMaterial === 'false') setMaterialYou(savedMaterial === 'true');
        if (savedAccent && Object.prototype.hasOwnProperty.call(accents, savedAccent)) setAccent(savedAccent);
        if (['classic', 'floating'].includes(savedNav)) setNavStyle(savedNav);
        if (['compact', 'comfortable'].includes(savedDensity)) setDensity(savedDensity);
        if (savedAnimations === 'true' || savedAnimations === 'false') setAnimations(savedAnimations === 'true');
      } finally {
        if (active) setAnimationPreferenceReady(true);
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;
    let preferenceChanged = false;
    let subscription = null;

    AccessibilityInfo.isReduceMotionEnabled()
      .then((enabled) => {
        // Do not overwrite a newer change event with the earlier initial read.
        if (active && !preferenceChanged) {
          setReduceMotionEnabled(Boolean(enabled));
        }
      })
      .catch(() => {
        if (active && !preferenceChanged) setReduceMotionEnabled(false);
      });

    try {
      subscription = AccessibilityInfo.addEventListener(
        'reduceMotionChanged',
        (enabled) => {
          preferenceChanged = true;
          if (active) setReduceMotionEnabled(Boolean(enabled));
        },
      );
    } catch {
      // Keep the app-level animation preference available if the platform
      // does not expose a system Reduce Motion event.
    }

    return () => {
      active = false;
      subscription?.remove?.();
    };
  }, []);

  const colorScheme = mode === 'system' ? systemScheme : mode;
  const theme = useMemo(() => {
    const fallback = colorScheme === 'dark' ? luxDark : luxLight;
    const dynamic = materialYou && dynamicTheme?.[colorScheme] ? { ...fallback, ...dynamicTheme[colorScheme] } : fallback;
    if (accent === 'blue' || materialYou) return dynamic;
    return { ...dynamic, primary: accents[accent], primaryContainer: colorScheme === 'dark' ? `${accents[accent]}55` : `${accents[accent]}18` };
  }, [colorScheme, materialYou, dynamicTheme, accent]);

  const persist = async (key, value) => setItem(key, value);
  const setThemeMode = async value => { if (!['system', 'light', 'dark'].includes(value)) return; setMode(value); await persist('lux-theme-mode', value); };
  const setMaterialYouEnabled = async value => { if (typeof value !== 'boolean') return; setMaterialYou(value); await persist('lux-material-you', value); };
  const setAccentColor = async value => { if (!accents[value]) return; setAccent(value); await persist('lux-accent', value); };
  const setNavigationStyle = async value => { if (!['classic', 'floating'].includes(value)) return; setNavStyle(value); await persist('lux-nav-style', value); };
  const setDensityMode = async value => { if (!['compact', 'comfortable'].includes(value)) return; setDensity(value); await persist('lux-density', value); };
  const setAnimationsEnabled = async value => { if (typeof value !== 'boolean') return; setAnimations(value); await persist('lux-animations', value); };

  return <ThemeContext.Provider value={{ theme, mode, setThemeMode, materialYou, setMaterialYouEnabled, accent, accents, setAccentColor, navStyle, setNavigationStyle, density, setDensityMode, animations, setAnimationsEnabled, animationPreferenceReady, reduceMotionEnabled, colorScheme }}>
    {children}
  </ThemeContext.Provider>;
}

export function useTheme() {
  const value = useContext(ThemeContext);
  if (!value) throw new Error('useTheme must be used inside ThemeProvider');
  return value;
}
