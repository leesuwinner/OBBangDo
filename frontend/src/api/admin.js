export async function fetchMembers() {
  const res = await fetch('/api/admin/members');
  if (!res.ok) throw new Error(res.status === 403 ? '관리자만 볼 수 있어요.' : '로그인이 필요해요.');
  return res.json();
}

export async function fetchPointHistory(id) {
  const res = await fetch(`/api/admin/members/${id}/points`);
  if (!res.ok) throw new Error('포인트 내역을 불러오지 못했어요.');
  return res.json();
}

export async function adjustPoints(id, amount, reason) {
  const res = await fetch(`/api/admin/members/${id}/points`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ amount, reason }),
  });
  const body = await res.json().catch(() => null);
  if (!res.ok) throw new Error(body?.message ?? '포인트 조정에 실패했어요.');
  return body;
}