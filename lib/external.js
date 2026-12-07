import { Linking } from 'react-native';
import { normalizeExternalUrl } from './safeUrl';

export async function openExternal(url) {
  const finalUrl = normalizeExternalUrl(url);
  if (!finalUrl) return false;

  try {
    await Linking.openURL(finalUrl);
    return true;
  } catch (error) {
    if (__DEV__) console.warn('[LuxJSON] Erro ao abrir link:', finalUrl, error);
    return false;
  }
}
