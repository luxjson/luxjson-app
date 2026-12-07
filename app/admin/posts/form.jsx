import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, Switch, TextInput, View } from 'react-native';
import { useEffect, useState } from 'react';
import { useLocalSearchParams, useRouter } from 'expo-router';
import { AppText, DisplayText } from '../../../components/AppText';
import Screen from '../../../components/Screen';
import LoadingView from '../../../components/LoadingView';
import BackButton from '../../../components/BackButton';
import AppHeader from '../../../components/AppHeader';
import { useTheme } from '../../../context/ThemeContext';
import { useLanguage } from '../../../context/LanguageContext';
import { useAuth } from '../../../context/AuthContext';

export default function PostForm() {
  const { id } = useLocalSearchParams(); const editing = !!id; const router = useRouter(); const { theme } = useTheme(); const { t } = useLanguage(); const { api } = useAuth();
  const [form, setForm] = useState({ title: '', content: '', excerpt: '', cover_image: '', published: true }); const [loadedPostId, setLoadedPostId] = useState(null); const [saving, setSaving] = useState(false); const [error, setError] = useState('');
  const loading = Boolean(id) && loadedPostId !== String(id);
  useEffect(() => {
    if (!editing) return undefined;

    const controller = new AbortController();
    let active = true;

    api.get(`/blog/posts/id/${encodeURIComponent(String(id))}`, { signal: controller.signal })
      .then((response) => {
        if (!active) return;
        const post = response.data?.post;
        if (!post) {
          setError(t.loadError);
          return;
        }
        setForm({
          title: post.title || '',
          content: post.content || '',
          excerpt: post.excerpt || '',
          cover_image: post.cover_image || '',
          published: post.published ?? true,
        });
      })
      .catch((requestError) => {
        if (active && requestError?.code !== 'ERR_CANCELED') setError(t.loadError);
      })
      .finally(() => {
        if (active) setLoadedPostId(String(id));
      });

    return () => {
      active = false;
      controller.abort();
    };
  }, [api, editing, id, t.loadError]);
  const save = async () => { setSaving(true); setError(''); try { const endpoint = editing ? `/blog/posts/${encodeURIComponent(String(id))}` : '/blog/posts'; const response = editing ? await api.put(endpoint, form) : await api.post(endpoint, form); if (response.data.success) router.replace('/admin/posts'); else setError(response.data.message || t.error); } catch (e) { setError(e.response?.data?.message || t.error); } finally { setSaving(false); } };
  if (loading) return <Screen><LoadingView label={t.loadingPost} /></Screen>;
  return <Screen><KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}><ScrollView contentContainerStyle={styles.container} keyboardShouldPersistTaps="handled"><AppHeader title={t.adminLabel} /><BackButton fallback="/admin/posts" /><DisplayText style={styles.title}>{editing ? t.editPost : t.createPost}</DisplayText>{error ? <AppText style={{ color: theme.error }}>{error}</AppText> : null}{[['title',t.title,t.titlePlaceholder],['excerpt',t.excerpt,t.excerptPlaceholder],['cover_image',t.cover,'https://exemplo.com/imagem.jpg']].map(([key,label,placeholder]) => <View key={key} style={styles.group}><AppText style={styles.label}>{label}</AppText><TextInput value={form[key]} onChangeText={value => setForm(p => ({ ...p, [key]: value }))} placeholder={placeholder} placeholderTextColor={theme.onSurfaceVariant} style={[styles.input, { color: theme.onSurface, backgroundColor: theme.card, borderColor: theme.surfaceVariant }]} autoCapitalize="none" /></View>)}<View style={styles.group}><AppText style={styles.label}>{t.content}</AppText><TextInput multiline value={form.content} onChangeText={value => setForm(p => ({ ...p, content: value }))} placeholder={t.contentPlaceholder} placeholderTextColor={theme.onSurfaceVariant} style={[styles.input, styles.textarea, { color: theme.onSurface, backgroundColor: theme.card, borderColor: theme.surfaceVariant }]} /></View><View style={styles.publish}><AppText style={styles.label}>{t.publishedLabel}</AppText><Switch value={form.published} onValueChange={value => setForm(p => ({ ...p, published: value }))} trackColor={{ false: theme.surfaceVariant, true: theme.primaryContainer }} thumbColor={form.published ? theme.primary : theme.onSurfaceVariant} /></View><Pressable disabled={saving} onPress={save} style={[styles.button, { backgroundColor: theme.primary, opacity: saving ? .6 : 1 }]}><AppText style={{ color: theme.onPrimary, fontWeight: '700' }}>{saving ? t.saving : editing ? t.update : t.create}</AppText></Pressable><Pressable onPress={() => router.back()} style={[styles.button, { backgroundColor: theme.surfaceVariant }]}><AppText>{t.cancel}</AppText></Pressable></ScrollView></KeyboardAvoidingView></Screen>;
}
const styles = StyleSheet.create({ container: { padding: 18, paddingBottom: 100, gap: 14 }, title: { fontSize: 34, marginBottom: 4 }, group: { gap: 7 }, label: { fontFamily: 'LuxFirsNeue', letterSpacing: 1, fontSize: 12 }, input: { minHeight: 54, borderWidth: 1, borderRadius: 18, paddingHorizontal: 16, fontFamily: 'LuxFirsNeue' }, textarea: { minHeight: 230, paddingTop: 15, textAlignVertical: 'top' }, publish: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }, button: { minHeight: 52, borderRadius: 26, alignItems: 'center', justifyContent: 'center' } });
