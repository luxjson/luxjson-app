import { FlatList, Image, Pressable, StyleSheet, View, RefreshControl  } from "react-native";
import { useEffect, useState } from "react";
import { MaterialIcons } from "@react-native-vector-icons/material-icons/static";
import { useRouter } from "expo-router";
import Screen from "../../components/Screen";
import AppHeader from "../../components/AppHeader";
import SectionHeader from "../../components/SectionHeader";
import { AppText, DisplayText } from "../../components/AppText";
import LoadingView from "../../components/LoadingView";
import { useTheme } from "../../context/ThemeContext";
import { api, unwrapList } from "../../lib/api";
import { useLanguage } from "../../context/LanguageContext";
import { resolveImageUrl } from "../../lib/safeUrl";
import { scaleDensityStyle } from "../../lib/density";

function Card({ post }) {
  const { theme, density } = useTheme();
  const { locale, t } = useLanguage();
  const router = useRouter();
  const coverImage = resolveImageUrl(post.cover_image);
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`${t.blog}: ${post.title}`}
      onPress={() => router.push(`/blog/${encodeURIComponent(String(post.slug || ''))}`)}
      style={({ pressed }) => [
        scaleDensityStyle(styles.card, density),
        { backgroundColor: theme.card, borderColor: theme.surfaceVariant },
        pressed && { opacity: 0.9 },
      ]}
    >
      {coverImage ? (
        <Image source={{ uri: coverImage }} style={scaleDensityStyle(styles.cover, density)} />
      ) : (
        <View
          style={[
            scaleDensityStyle(styles.cover, density),
            {
              backgroundColor: theme.primaryContainer,
              alignItems: "center",
              justifyContent: "center",
            },
          ]}
        >
          <MaterialIcons name="article" size={44} color={theme.primary} />
        </View>
      )}
      <View style={styles.content}>
        <DisplayText numberOfLines={2} style={styles.title}>
          {post.title}
        </DisplayText>
        {post.excerpt ? (
          <AppText muted numberOfLines={3} style={styles.excerpt}>
            {post.excerpt}
          </AppText>
        ) : null}
        <View style={scaleDensityStyle(styles.meta, density)}>
          <AppText muted style={styles.metaText}>
            {new Date(post.published_at || post.created_at).toLocaleDateString(
              locale
            )}
          </AppText>
          {post.views > 0 ? (
            <AppText muted style={styles.metaText}>
              ◉ {post.views}
            </AppText>
          ) : null}
          <MaterialIcons name="arrow-forward" size={18} color={theme.primary} />
        </View>
      </View>
    </Pressable>
  );
}
export default function Blog() {
  const { theme, density } = useTheme();
  const { t } = useLanguage();
  const [posts, setPosts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [refreshing, setRefreshing] = useState(false); 
  const fetchPosts = async () => {
    try {
      const r = await api.get("/blog/posts?limit=10&publishedOnly=true");
      setPosts(unwrapList(r));
      setError(false);
    } catch {
      setPosts([]);
      setError(true);
    }
  };

  const onRefresh = async () => {
    setRefreshing(true);
    await fetchPosts();
    setRefreshing(false);
  };
  
  useEffect(() => {
    let active = true;

    api.get("/blog/posts?limit=10&publishedOnly=true")
      .then((response) => {
        if (!active) return;
        setPosts(unwrapList(response));
        setError(false);
      })
      .catch(() => {
        if (!active) return;
        setPosts([]);
        setError(true);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);




  if (loading)
    return (
      <Screen>
        <LoadingView label={t.loadingPosts} />
      </Screen>
    );
  return (
    <Screen>
      <FlatList
        data={posts}
        keyExtractor={(item) => String(item.id || item.slug)}
        contentContainerStyle={scaleDensityStyle(styles.container, density)}
        showsVerticalScrollIndicator={false}
        ListHeaderComponent={
          <>
            <AppHeader title={t.blog} />
            <SectionHeader title={t.blogNews} description={t.blogDesc} />
          </>
        }
        renderItem={({ item }) => <Card post={item} />}
        ListEmptyComponent={
          <View style={[scaleDensityStyle(styles.empty, density), { backgroundColor: theme.card }]}>
            <MaterialIcons
              name={error ? "cloud-off" : "article"}
              size={50}
              color={theme.onSurfaceVariant}
            />
            <AppText muted>{error ? t.loadError : t.noPublished}</AppText>
          </View>
        }
        refreshControl={
          <RefreshControl 
            refreshing={refreshing} 
            onRefresh={onRefresh} 
            colors={[theme.primary]}
            tintColor={theme.primary}
          />
        }
      />
    </Screen>
  );
}
const styles = StyleSheet.create({
  container: { padding: 18, paddingBottom: 100 },
  card: {
    borderWidth: 1,
    borderRadius: 28,
    overflow: "hidden",
    marginBottom: 14,
  },
  cover: { width: "100%", height: 190 },
  content: { padding: 18, gap: 10 },
  title: { fontSize: 23, lineHeight: 27 },
  excerpt: { fontSize: 14, lineHeight: 21 },
  meta: { flexDirection: "row", alignItems: "center", gap: 14, marginTop: 2 },
  metaText: { fontSize: 12 },
  empty: { borderRadius: 28, padding: 40, alignItems: "center", gap: 12 },
});
