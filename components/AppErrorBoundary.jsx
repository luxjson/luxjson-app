import React from 'react';
import {
  Platform,
  Pressable,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import * as Clipboard from 'expo-clipboard';
import * as SplashScreen from 'expo-splash-screen';
import {
  DEBUG_TOOLS_ENABLED,
  formatDebugReport,
  recordDebugError,
} from '../lib/debugLog';

export default class AppErrorBoundary extends React.Component {
  state = { hasError: false, copied: false };

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  componentDidCatch(error, info) {
    recordDebugError(error, 'react.error-boundary', {
      componentStack: info?.componentStack || null,
    });

    try {
      SplashScreen.hide();
    } catch (hideError) {
      recordDebugError(hideError, 'startup.splash.boundary-hide');
    }
  }

  copyReport = async () => {
    try {
      await Clipboard.setStringAsync(formatDebugReport({
        platform: Platform.OS,
        osVersion: String(Platform.Version),
        runtime: 'JavaScript / React Native',
      }));
      this.setState({ copied: true });
    } catch (error) {
      recordDebugError(error, 'debug.copy-report');
    }
  };

  render() {
    if (!this.state.hasError) return this.props.children;

    return (
      <View style={styles.container}>
        <Text style={styles.errorMark}>ERROR</Text>
        <Text style={styles.title}>The app encountered an error</Text>
        <Text style={styles.message}>
          A screen failed while rendering. Close and reopen the app. The
          diagnostic report can help identify the cause.
        </Text>
        {DEBUG_TOOLS_ENABLED ? (
          <Pressable
            accessibilityRole="button"
            onPress={this.copyReport}
            style={styles.button}
          >
            <Text style={styles.buttonText}>
              {this.state.copied ? 'Report copied' : 'Copy debug report'}
            </Text>
          </Pressable>
        ) : null}
      </View>
    );
  }
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#101114',
    alignItems: 'center',
    justifyContent: 'center',
    padding: 28,
    gap: 14,
  },
  errorMark: { color: '#F26B6B', fontSize: 12, fontWeight: '800', letterSpacing: 2 },
  title: { color: '#FFFFFF', fontSize: 22, fontWeight: '700', textAlign: 'center' },
  message: { color: '#C4C6CC', fontSize: 14, lineHeight: 21, textAlign: 'center' },
  button: {
    minHeight: 48,
    borderRadius: 24,
    paddingHorizontal: 18,
    backgroundColor: '#1434CB',
    alignItems: 'center',
    justifyContent: 'center',
    flexDirection: 'row',
    gap: 9,
    marginTop: 8,
  },
  buttonText: { color: '#FFFFFF', fontSize: 14, fontWeight: '700' },
});
