export function getBlogPostFailureState(error) {
  return Number(error?.response?.status) === 404 ? 'not-found' : 'unavailable';
}
