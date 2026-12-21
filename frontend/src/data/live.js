import { api } from '../api.js';
import { buildStats, toBakery, toCategory, toProduct, toRoundRow, uniqueById } from './adapters.js';

// 서버에서 상품·빵집·카테고리·회차를 한 번에 불러와 시안이 쓰는 모양으로 돌려줘요.
export async function loadLiveData() {
  const [rawProducts, rawRounds] = await Promise.all([api.products(), api.rounds()]);

  const summaries = (
    await Promise.all(rawRounds.map((round) => api.roundSummary(round.id).catch(() => null)))
  ).filter(Boolean);
  const stats = buildStats(summaries);

  const products = rawProducts
    .map((product) => toProduct(product, stats.get(product.id)))
    .sort((a, b) => a.id - b.id);

  // 빵집·카테고리 목록 API가 있으면 쓰고, 없으면 상품·회차 데이터에 들어 있는 정보를 모아 써요.
  const rawBakeries = await api.bakeries().catch(() => null);
  const bakerySource = Array.isArray(rawBakeries)
    ? rawBakeries
    : uniqueById([...rawProducts.map((product) => product.bakery), ...rawRounds.map((round) => round.bakery)]);
  const bakeries = bakerySource.map((bakery) => toBakery(bakery, products)).sort((a, b) => a.id - b.id);

  const rawCategories = await api.categories().catch(() => null);
  const categorySource = Array.isArray(rawCategories)
    ? rawCategories
    : uniqueById(rawProducts.map((product) => product.category));
  const categories = categorySource.map(toCategory).sort((a, b) => a.id - b.id);

  const rounds = summaries.map(toRoundRow).sort((a, b) => b.id - a.id);

  return { products, bakeries, categories, rounds };
}
