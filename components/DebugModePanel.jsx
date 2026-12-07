import { useEffect, useState } from 'react';
import {
  Platform,
  Pressable,
  StyleSheet,
  View,
} from 'react-native';
import { MaterialIcons } from '@react-native-vector-icons/material-icons/static';
import * as Clipboard from 'expo-clipboard';
import Constants from 'expo-constants';
import { AppText, DisplayText } from './AppText';
import {
  clearDebugLogs,
  formatDebugReport,
  getDebugLogs,
  subscribeDebugLogs,
  recordDebugError,
} from '../lib/debugLog';

export default function DebugModePanel({ theme }) {
  const [logs, setLogs] = useState(getDebugLogs);
  const [notice, setNotice] = useState('');

  useEffect(() => subscribeDebugLogs(setLogs), []);

  const copyReport = async () => {
    try {
      await Clipboard.setStringAsync(formatDebugReport({
        platform: Platform.OS,
        osVersion: String(Platform.Version),
        appVersion: Constants.expoConfig?.version || 'unknown',
        runtime: 'JavaScript / React Native',
      }));
      setNotice('Diagnostic report copied. Paste it into the conversation.');
    } catch (error) {
      recordDebugError(error, 'debug.copy-report');
      setNotice('Could not copy the report. Try again.');
    }
  };

  const clear = () => {
    clearDebugLogs();
    setNotice('Diagnostic log cleared.');
  };

  return (
    <View style={styles.container}>
      <View style={styles.heading}>
        <View style={[styles.icon, { backgroundColor: theme.primaryContainer }]}>
          <MaterialIcons name="bug-report" size={23} color={theme.primary} />
        </View>
        <View style={styles.headingCopy}>
          <DisplayText style={styles.title}>Debug mode</DisplayText>
          <AppText muted style={styles.subtitle}>
            Local diagnostics for this app session
          </AppText>
        </View>
      </View>

      <View style={[styles.info, { backgroundColor: theme.card, borderColor: theme.surfaceVariant }]}>
        <AppText style={styles.infoTitle}>What is collected</AppText>
        <AppText muted style={styles.infoText}>
          JavaScript exceptions, React render errors, unhandled promise rejections,
          console errors and warnings, startup events, and failed API requests.
        </AppText>
        <AppText muted style={styles.infoText}>
          Native Android crashes that happen before JavaScript starts are not
          visible here; those require Android system logs (Logcat).
        </AppText>
        <AppText muted style={styles.infoText}>
          Authentication headers, passwords, tokens and API keys are redacted
          from diagnostic entries where detected.
        </AppText>
      </View>

      <View style={styles.actions}>
        <ActionButton
          icon="content-copy"
          label="Copy report"
          primary
          theme={theme}
          onPress={copyReport}
        />
        <ActionButton
          icon="delete-outline"
          label="Clear"
          theme={theme}
          onPress={clear}
          disabled={logs.length === 0}
        />
      </View>

      {notice ? (
        <AppText muted style={styles.notice} accessibilityRole="text">
          {notice}
        </AppText>
      ) : null}

      <View style={styles.logHeading}>
        <AppText style={styles.logTitle}>Captured output</AppText>
        <AppText muted>{logs.length} entries</AppText>
      </View>

      {logs.length === 0 ? (
        <View style={[styles.empty, { backgroundColor: theme.card, borderColor: theme.surfaceVariant }]}>
          <MaterialIcons name="check-circle-outline" size={30} color={theme.primary} />
          <AppText muted>No diagnostics have been captured in this session.</AppText>
        </View>
      ) : (
        [...logs].reverse().map((entry) => (
          <View
            key={entry.id}
            style={[
              styles.entry,
              { backgroundColor: theme.card, borderColor: theme.surfaceVariant },
            ]}
          >
            <View style={styles.entryMeta}>
              <AppText
                style={[
                  styles.level,
                  { color: entry.level === 'error'
                    ? theme.error
                    : entry.level === 'warning'
                      ? theme.primary
                      : theme.onSurfaceVariant },
                ]}
              >
                {entry.level.toUpperCase()}
              </AppText>
              <AppText muted style={styles.source}>{entry.source}</AppText>
              <AppText muted style={styles.timestamp}>
                {new Date(entry.timestamp).toLocaleString()}
              </AppText>
            </View>
            <AppText style={styles.message}>{entry.message}</AppText>
            {entry.stack ? (
              <AppText muted style={styles.stack}>{entry.stack}</AppText>
            ) : null}
            {entry.details ? (
              <AppText muted style={styles.stack}>
                {JSON.stringify(entry.details, null, 2)}
              </AppText>
            ) : null}
          </View>
        ))
      )}
    </View>
  );
}

function ActionButton({ icon, label, primary = false, theme, onPress, disabled = false }) {
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      style={[
        styles.button,
        { backgroundColor: primary ? theme.primary : theme.surfaceVariant },
        disabled && styles.disabled,
      ]}
    >
      <MaterialIcons
        name={icon}
        size={18}
        color={primary ? theme.onPrimary : theme.onSurface}
      />
      <AppText style={{ color: primary ? theme.onPrimary : theme.onSurface, fontWeight: '700' }}>
        {label}
      </AppText>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  container: { gap: 14 },
  heading: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  icon: { width: 48, height: 48, borderRadius: 16, alignItems: 'center', justifyContent: 'center' },
  headingCopy: { flex: 1, gap: 3 },
  title: { fontSize: 24 },
  subtitle: { fontSize: 12 },
  info: { borderWidth: 1, borderRadius: 22, padding: 16, gap: 9 },
  infoTitle: { fontSize: 14, fontWeight: '700' },
  infoText: { fontSize: 12, lineHeight: 18 },
  actions: { flexDirection: 'row', flexWrap: 'wrap', gap: 9 },
  button: { minHeight: 44, borderRadius: 22, paddingHorizontal: 15, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8 },
  disabled: { opacity: 0.45 },
  notice: { fontSize: 12 },
  logHeading: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginTop: 4 },
  logTitle: { fontSize: 16, fontWeight: '700' },
  empty: { borderWidth: 1, borderRadius: 20, padding: 20, alignItems: 'center', gap: 8 },
  entry: { borderWidth: 1, borderRadius: 18, padding: 13, gap: 8 },
  entryMeta: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 8 },
  level: { fontSize: 10, fontWeight: '800' },
  source: { fontSize: 10, flex: 1 },
  timestamp: { fontSize: 10 },
  message: { fontFamily: 'monospace', fontSize: 12, lineHeight: 17 },
  stack: { fontFamily: 'monospace', fontSize: 10, lineHeight: 15 },
});
