const size = 21;
const corners = [[0, 0], [0, 14], [14, 0]];

function isDark(row, column) {
  for (const [top, left] of corners) {
    const y = row - top;
    const x = column - left;
    if (y < -1 || y > 7 || x < -1 || x > 7) continue;
    if (y === -1 || y === 7 || x === -1 || x === 7) return false;
    return y === 0 || y === 6 || x === 0 || x === 6 || (y >= 2 && y <= 4 && x >= 2 && x <= 4);
  }

  return ((row * 17) ^ (column * 29) ^ (row * column * 7)) % 13 < 6;
}

const darkCells = Array.from({ length: size * size }, (_, index) => ({
  row: Math.floor(index / size),
  column: index % size,
})).filter(({ row, column }) => isDark(row, column));

export default function PreviewQr() {
  return (
    <div className="obd-demo-qr" role="img" aria-label="스캔할 수 없는 시연용 QR 모양">
      {darkCells.map(({ row, column }) => (
        <span key={row * size + column} style={{ gridRow: row + 1, gridColumn: column + 1 }} />
      ))}
    </div>
  );
}
