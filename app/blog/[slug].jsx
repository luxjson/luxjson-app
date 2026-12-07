import { Image, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { useEffect, useState } from 'react';
import { useLocalSearchParams, useRouter } from 'expo-router';
import { MaterialIcons } from '@react-native-vector-icons/material-icons/static';
import Screen from '../../components/Screen';
import LoadingView from '../../components/LoadingView';
import BackButton from '../../components/BackButton';
import AppHeader from '../../components/AppHeader';
import { AppText, DisplayText } from '../../components/AppText';
import { useTheme } from '../../context/ThemeContext';
import { api, unwrapObject } from '../../lib/api';
import { useLanguage } from '../../context/LanguageContext';
import { resolveImageUrl } from '../../lib/safeUrl';
import { normalizeBlogContent } from '../../lib/blogContent';
import { getBlogPostFailureState } from '../../lib/resourceState';
import { scaleDensityStyle } from '../../lib/density';

function renderContent(content, theme) {
  return String(content || '').split(/\n{2,}/).map((block, index) => {
    const text = block.trim();
    if (!text) return null;
    if (text.startsWith('#### ')) return <DisplayText key={index} style={[styles.h4, { color: theme.onSurface }]}>{text.slice(5)}</DisplayText>;
    if (text.startsWith('### ')) return <DisplayText key={index} style={[styles.h3, { color: theme.onSurface }]}>{text.slice(4)}</DisplayText>;
    if (text.startsWith('## ')) return <DisplayText key={index} style={[styles.h2, { color: theme.onSurface }]}>{text.slice(3)}</DisplayText>;
    if (text.startsWith('# ')) return <DisplayText key={index} style={[styles.h1, { color: theme.onSurface }]}>{text.slice(2)}</DisplayText>;
    if (text.startsWith('> ')) return <AppText key={index} muted style={[styles.quote, { borderLeftColor: theme.primary }]}>{text.slice(2)}</AppText>;
    return <AppText key={index} style={[styles.paragraph, { color: theme.onSurface }]}>{text.replace(/\*\*/g, '').replace(/[\x60]/g, '')}</AppText>;
  });
}

export default function BlogPost() {
  const { slug } = useLocalSearchParams();
  const postSlug = Array.isArray(slug) ? slug[0] : slug;
  const router = useRouter();
  const { theme, density } = useTheme();
  const { t, locale } = useLanguage();
  const [retryKey, setRetryKey] = useState(0);
  const [postState, setPostState] = useState({
    slug: null,
    retryKey: null,
    post: null,
    loading: true,
    error: null,
  });

  const invalidSlug = !postSlug || typeof postSlug !== 'string';
  const matchesCurrentRequest =
    postState.slug === postSlug && postState.retryKey === retryKey;
  const loading = !invalidSlug && (!matchesCurrentRequest || postState.loading);
  const post = matchesCurrentRequest ? postState.post : null;
  const error = invalidSlug
    ? 'not-found'
    : matchesCurrentRequest
      ? postState.error
      : null;

  useEffect(() => {
    if (!postSlug || typeof postSlug !== 'string') return undefined;

    let active = true;
    const controller = new AbortController();

    api.get(`/blog/posts/${encodeURIComponent(postSlug)}`, {
      signal: controller.signal,
      timeout: 12_000,
    })
      .then((response) => {
        if (!active) return;
        const nextPost = unwrapObject(response, 'post');
        setPostState({
          slug: postSlug,
          retryKey,
          post: nextPost,
          loading: false,
          error: nextPost ? null : 'not-found',
        });
      })
      .catch((requestError) => {
        if (!active || requestError?.code === 'ERR_CANCELED') return;
        setPostState({
          slug: postSlug,
          retryKey,
          post: null,
          loading: false,
          error: getBlogPostFailureState(requestError),
        });
      });

    return () => {
      active = false;
      controller.abort();
    };
  }, [postSlug, retryKey]);

  if (loading) return <Screen><LoadingView /></Screen>;

  if (!post) {
    const notFound = error === 'not-found';
    return (
      <Screen>
        <View style={scaleDensityStyle(styles.error, density)}>
          <MaterialIcons
            name={notFound ? 'article' : 'cloud-off'}
            size={48}
            color={theme.onSurfaceVariant}
          />
          {notFound ? (
            <DisplayText style={styles.errorTitle}>404</DisplayText>
          ) : null}
          <AppText muted>{notFound ? t.postNotFound : t.loadError}</AppText>
          {!notFound ? (
            <Pressable
              accessibilityRole="button"
              onPress={() => setRetryKey((value) => value + 1)}
              style={[scaleDensityStyle(styles.button, density), { backgroundColor: theme.primary }]}
            >
              <AppText style={{ color: theme.onPrimary }}>{t.retry}</AppText>
            </Pressable>
          ) : null}
          <Pressable
            accessibilityRole="button"
            onPress={() => router.back()}
            style={[scaleDensityStyle(styles.button, density), { backgroundColor: theme.surfaceVariant }]}
          >
            <AppText style={{ color: theme.onSurface }}>{t.back}</AppText>
          </Pressable>
        </View>
      </Screen>
    );
  }

  const coverImage = resolveImageUrl(post.cover_image);
  const articleContent = normalizeBlogContent(post.content);
  const minutes = Math.max(1, Math.ceil(articleContent.split(/\s+/).filter(Boolean).length / 200));

  return (
    <Screen>
      <ScrollView contentContainerStyle={scaleDensityStyle(styles.container, density)} showsVerticalScrollIndicator={false}>
        <AppHeader title={t.blog} />
        <BackButton fallback="/(tabs)/blog" />
        <View style={[scaleDensityStyle(styles.article, density), { backgroundColor: theme.card, borderColor: theme.surfaceVariant, borderWidth: 1 }]}>
          <DisplayText style={styles.title}>{post.title}</DisplayText>
          <View style={styles.meta}>
            <AppText style={{ color: theme.onSurfaceVariant }}>{new Date(post.published_at || post.created_at).toLocaleDateString(locale)}</AppText>
            <AppText style={{ color: theme.onSurfaceVariant }}>{minutes} {t.readMinutes}</AppText>
            {post.views ? <AppText style={{ color: theme.onSurfaceVariant }}>{post.views} {t.views}</AppText> : null}
          </View>
          {coverImage ? <Image source={{ uri: coverImage }} style={scaleDensityStyle(styles.cover, density)} /> : null}
          <View>{renderContent(articleContent, theme)}</View>
          <Pressable onPress={() => router.back()} style={[scaleDensityStyle(styles.button, density), { backgroundColor: theme.primary }]}>
            <AppText style={{ color: theme.onPrimary }}>{t.backToBlog}</AppText>
          </Pressable>
        </View>
      </ScrollView>
    </Screen>
  );
}

const styles = StyleSheet.create({
  container: { padding: 18, paddingBottom: 100, gap: 16 },
  article: { borderRadius: 30, padding: 22 },
  title: { fontSize: 34, lineHeight: 39 },
  meta: { flexDirection: 'row', flexWrap: 'wrap', gap: 12, marginTop: 12, marginBottom: 22 },
  cover: { width: '100%', height: 210, borderRadius: 20, marginBottom: 24 },
  h1: { fontSize: 30, marginTop: 18, marginBottom: 12 },
  h2: { fontSize: 25, marginTop: 18, marginBottom: 10 },
  h3: { fontSize: 21, marginTop: 16, marginBottom: 8 },
  h4: { fontSize: 18, marginTop: 14, marginBottom: 7 },
  paragraph: { fontSize: 16, lineHeight: 28, marginBottom: 18 },
  quote: { fontSize: 16, lineHeight: 25, borderLeftWidth: 3, paddingLeft: 14, marginVertical: 12 },
  button: { minHeight: 50, borderRadius: 25, paddingHorizontal: 20, alignItems: 'center', justifyContent: 'center', marginTop: 10 },
  error: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 14, padding: 24 },
  errorTitle: { fontSize: 90 },
});
