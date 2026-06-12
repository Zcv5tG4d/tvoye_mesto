const fs = require('fs');
const svgPath = process.argv[2];
const outPath = process.argv[3];
const svg = fs.readFileSync(svgPath, 'utf8');
const paths = [...svg.matchAll(/<path d="([^"]+)" fill="url\(#paint/g)].map((m) => m[1]);
let xml = '<?xml version="1.0" encoding="utf-8"?>\n';
xml += '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n';
xml += '    android:width="237dp"\n';
xml += '    android:height="29dp"\n';
xml += '    android:viewportWidth="289"\n';
xml += '    android:viewportHeight="81">\n';
for (const d of paths) {
  xml += `    <path android:fillColor="#9682E2" android:pathData="${d}"/>\n`;
}
xml += '</vector>\n';
fs.writeFileSync(outPath, xml);
console.log('written', paths.length, 'paths to', outPath);
