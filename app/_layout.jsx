import { Stack } from 'expo-router';
import { useFonts } from 'expo-font';
import { StatusBar } from 'expo-status-bar';
import { ThemeProvider, useTheme } from '../context/ThemeContext';
import { AuthProvider } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { useEffect, useState } from 'react';
import * as SplashScreen from 'expo-splash-screen';
import { AccessibilityInfo, View } from 'react-native';
import UpdateChecker from '../components/UpdateChecker';

SplashScreen.preventAutoHideAsync().catch(() => {});

function RootNavigator() {
  const { colorScheme, animations } = useTheme();
  const [reduceMotionEnabled, setReduceMotionEnabled] = useState(null);

  useEffect(() => {
    let active = true;

    AccessibilityInfo.isReduceMotionEnabled()
      .then((enabled) => {
        if (active) setReduceMotionEnabled(Boolean(enabled));
      })
      .catch(() => {
        if (active) setReduceMotionEnabled(false);
      });

    const subscription = AccessibilityInfo.addEventListener(
      'reduceMotionChanged',
      setReduceMotionEnabled,
    );

    return () => {
      active = false;
      subscription.remove();
    };
  }, []);

  // Keep route transitions off until the operating-system preference is known.
  const transitionsEnabled = animations && reduceMotionEnabled === false;

  return (
    <View style={{ flex: 1 }}>
      <StatusBar
        style={colorScheme === 'dark' ? 'light' : 'dark'}
      />

      <Stack
        screenOptions={{
          headerShown: false,
          animation: transitionsEnabled ? 'slide_from_right' : 'none',
          animationDuration: transitionsEnabled ? 220 : 0,
        }}
      />
    </View>
  );
}

export default function RootLayout() {
  const [loaded, error] = useFonts({
    LuxFirsNeue: require('../assets/fonts/BOLD.ttf'),
  });

  useEffect(() => {
    if (loaded || error) {
      SplashScreen.hideAsync().catch(() => {});
    }
  }, [loaded, error]);

  if (!loaded && !error) {
    return null;
  }

  return (
    <ThemeProvider>
      <LanguageProvider>
        <AuthProvider>
          <RootNavigator />
          <UpdateChecker />
        </AuthProvider>
      </LanguageProvider>
    </ThemeProvider>
  );
}