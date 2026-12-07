import { Stack } from 'expo-router';
import { useFonts } from 'expo-font';
import { StatusBar } from 'expo-status-bar';
import { ThemeProvider, useTheme } from '../context/ThemeContext';
import { AuthProvider } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { useEffect, useRef, useState } from 'react';
import * as SplashScreen from 'expo-splash-screen';
import { View } from 'react-native';
import UpdateChecker from '../components/UpdateChecker';
import AppErrorBoundary from '../components/AppErrorBoundary';
import { shouldAnimateMotion } from '../lib/motion';
import {
  installDebugHandlers,
  recordDebugError,
  recordDebugLog,
} from '../lib/debugLog';

const STARTUP_FONT_TIMEOUT_MS = 12_000;

installDebugHandlers();
recordDebugLog('info', 'startup', 'Root layout module loaded.');

SplashScreen.preventAutoHideAsync()
  .then((prevented) => {
    if (!prevented) {
      recordDebugLog('warning', 'startup.splash', 'Native splash screen was already hidden.');
    }
  })
  .catch((error) => {
    recordDebugError(error, 'startup.splash.prevent-auto-hide');
  });

function RootNavigator() {
  const { colorScheme, animations, animationPreferenceReady, reduceMotionEnabled } = useTheme();
  const transitionsEnabled = shouldAnimateMotion(animations, reduceMotionEnabled, animationPreferenceReady);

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
  return (
    <AppErrorBoundary>
      <RootContent />
    </AppErrorBoundary>
  );
}

function RootContent() {
  const [loaded, error] = useFonts({
    LuxFirsNeue: require('../assets/fonts/BOLD.ttf'),
  });
  const [startupTimedOut, setStartupTimedOut] = useState(false);
  const splashHiddenRef = useRef(false);

  useEffect(() => {
    if (loaded || error) return undefined;

    const timeoutId = setTimeout(() => {
      recordDebugLog(
        'warning',
        'startup.fonts',
        'Custom font loading exceeded 12 seconds. Continuing with the system font fallback.',
      );
      setStartupTimedOut(true);
    }, STARTUP_FONT_TIMEOUT_MS);

    return () => clearTimeout(timeoutId);
  }, [loaded, error]);

  const appReady = loaded || Boolean(error) || startupTimedOut;

  useEffect(() => {
    if (!appReady || splashHiddenRef.current) return;

    splashHiddenRef.current = true;

    if (error) {
      recordDebugError(error, 'startup.fonts');
    } else if (startupTimedOut && !loaded) {
      recordDebugLog(
        'warning',
        'startup.fonts',
        'App startup continued without the custom font after the timeout.',
      );
    }

    try {
      SplashScreen.hide();
      recordDebugLog('info', 'startup.splash', 'Native splash screen hidden.');
    } catch (hideError) {
      recordDebugError(hideError, 'startup.splash.hide');
    }
  }, [appReady, error, loaded, startupTimedOut]);

  if (!appReady) {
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
