(function () {
const el = id => document.getElementById(id);
const WF = `name: alvyron-build
on:
  push:
    branches: ['build/**']
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 45
    steps:
      - uses: actions/checkout@v4
      - name: Ekstrak project
        run: |
          mkdir p && unzip -q source.zip -d p
          f=$(find p -maxdepth 4 -name pubspec.yaml | awk '{print length, $0}' | sort -n | head -n1 | cut -d' ' -f2-)
          if [ -n "$f" ]; then echo KIND=flutter >> $GITHUB_ENV; else
            f=$(find p -maxdepth 4 -name 'settings.gradle*' | awk '{print length, $0}' | sort -n | head -n1 | cut -d' ' -f2-)
            echo KIND=native >> $GITHUB_ENV; fi
          [ -n "$f" ] || { echo "ERROR: pubspec.yaml / settings.gradle tidak ditemukan"; exit 1; }
          echo "DIR=$(dirname "$f")" >> $GITHUB_ENV
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '17' }
      - uses: subosito/flutter-action@v2
        if: env.KIND == 'flutter'
        with: { channel: stable }
      - name: Build APK
        run: |
          cd "$DIR"
          T=debug; case "$GITHUB_REF_NAME" in build/release-*) T=release;; esac
          if [ $KIND = flutter ]; then flutter pub get; flutter build apk --$T
          elif [ -f gradlew ]; then sed -i 's/\\r$//' gradlew; bash gradlew assemble\${T^} --stacktrace
          else
            curl -fsSL -o /tmp/g.zip https://services.gradle.org/distributions/gradle-8.11.1-bin.zip
            unzip -q /tmp/g.zip -d /tmp; /tmp/gradle-8.11.1/bin/gradle assemble\${T^} --stacktrace
          fi
          mkdir "$GITHUB_WORKSPACE/out"
          find . -name '*.apk' -path '*outputs*' -exec cp {} "$GITHUB_WORKSPACE/out/" \\;
      - uses: actions/upload-artifact@v4
        with: { name: apk, path: out/*.apk, retention-days: 1, if-no-files-found: error }
`;
let token, repo, run, branch, timer, art, busy = false;
const status = t => { el('bldStatus').textContent = t; };
async function gh(path, method, body) {
  const r = await fetch('https://api.github.com' + path, { method: method || 'GET', cache: 'no-store',
    headers: { Authorization: 'Bearer ' + token, Accept: 'application/vnd.github+json' },
    body: body && JSON.stringify(body) });
  const j = r.status === 204 || r.status === 202 ? {} : await r.json();
  if (!r.ok) throw Object.assign(new Error('GitHub ' + r.status + ': ' + j.message), { status: r.status });
  return j;
}
const b64 = file => new Promise((ok, no) => { const r = new FileReader(); r.onload = () => ok(r.result.split(',')[1]); r.onerror = () => no(new Error('ZIP gagal dibaca')); r.readAsDataURL(file); });
function done() {
  busy = false; clearTimeout(timer); el('bldStart').disabled = false; el('bldCancel').hidden = true;
  if (branch) gh(`/repos/${repo}/git/refs/heads/${branch}`, 'DELETE').catch(() => {});
  branch = null;
}
function fail(msg) { status('Gagal: ' + msg); done(); }
window.bldLog = text => {
  const lines = text.split('\n').map(l => l.replace(/^\S+Z /, ''));
  const bad = lines.filter(l => /error|FAILURE|What went wrong|Exception:|^e: /i.test(l)).slice(0, 25);
  el('bldLogBox').textContent = (bad.length ? 'BARIS ERROR\n' + bad.join('\n') + '\n\nLOG TERAKHIR\n' : '') + lines.join('\n');
  el('bldLogBox').hidden = el('bldCopy').hidden = false;
};
window.bldDownload = p => status('Mengunduh APK ' + p + '%');
window.bldReady = () => { status('APK siap.'); el('bldGet').hidden = false; };
window.bldError = m => status(m);
async function poll() {
  try {
    if (!run) {
      run = (await gh(`/repos/${repo}/actions/runs?branch=${encodeURIComponent(branch)}`)).workflow_runs[0];
      if (!run && ++poll.tries > 24) return fail('Build tidak mulai. Pastikan Actions aktif dan token punya izin workflow.');
      status('Menunggu runner GitHub...');
    }
    if (run) {
      run = await gh(`/repos/${repo}/actions/runs/${run.id}`);
      const job = (await gh(`/repos/${repo}/actions/runs/${run.id}/jobs`)).jobs[0];
      const sec = Math.round((Date.now() - poll.start) / 1000);
      el('bldSteps').replaceChildren(...((job && job.steps) || []).map(s => {
        const d = document.createElement('div');
        const mark = s.conclusion === 'success' ? '✅' : s.conclusion === 'failure' ? '❌' : s.conclusion === 'skipped' ? '➖' : s.status === 'in_progress' ? '⏳' : '▫️';
        d.textContent = mark + ' ' + s.name; d.style.padding = '4px 0'; return d;
      }));
      status('Build berjalan, ' + Math.floor(sec / 60) + ' mnt ' + sec % 60 + ' dtk');
      if (run.status === 'completed') {
        if (run.conclusion === 'success') {
          art = (await gh(`/repos/${repo}/actions/runs/${run.id}/artifacts`)).artifacts[0];
          if (!art) return fail('APK tidak ditemukan.');
          done();
          if (window.AndroidBuild) AndroidBuild.download(token, art.archive_download_url);
          else status('Build berhasil. Unduh di ' + run.html_url);
          return;
        }
        fail('build ' + run.conclusion);
        if (job) {
          if (window.AndroidBuild && AndroidBuild.logs) AndroidBuild.logs(token, `https://api.github.com/repos/${repo}/actions/jobs/${job.id}/logs`);
          else window.bldLog('Buka log di ' + job.html_url);
        }
        return;
      }
    }
  } catch (e) {
    if (e.status === 401 || e.status === 403) return fail(e.message);
    status('Koneksi terganggu, mencoba lagi...');
  }
  if (busy) timer = setTimeout(poll, 5000);
}
el('bldStart').onclick = async () => {
  const file = el('ghZip').files[0], name = el('ghRepo').value.trim();
  token = el('ghToken').value.trim();
  if (!token || !name || !file) return status('Isi token, nama repo, dan pilih ZIP.');
  if (file.size > 40 * 1048576) return status('ZIP lebih dari 40 MB. Hapus folder build dan .gradle dulu.');
  busy = true; run = null; el('bldStart').disabled = true; el('bldSteps').replaceChildren();
  el('bldGet').hidden = el('bldLogBox').hidden = el('bldCopy').hidden = true;
  try {
    status('Menghubungkan GitHub...');
    repo = (await gh('/user')).login + '/' + name;
    let info;
    try { info = await gh('/repos/' + repo); }
    catch (e) { if (e.status !== 404) throw e; info = await gh('/user/repos', 'POST', { name, private: true, auto_init: true }); await new Promise(r => setTimeout(r, 3000)); }
    const head = (await gh(`/repos/${repo}/git/ref/heads/${info.default_branch}`)).object.sha;
    const base = (await gh(`/repos/${repo}/git/commits/${head}`)).tree.sha;
    status('Mengunggah ZIP...');
    const blob = await gh(`/repos/${repo}/git/blobs`, 'POST', { content: await b64(file), encoding: 'base64' });
    const tree = await gh(`/repos/${repo}/git/trees`, 'POST', { base_tree: base, tree: [
      { path: 'source.zip', mode: '100644', type: 'blob', sha: blob.sha },
      { path: '.github/workflows/alvyron-build.yml', mode: '100644', type: 'blob', content: WF } ] });
    const commit = await gh(`/repos/${repo}/git/commits`, 'POST', { message: 'build', tree: tree.sha, parents: [head] });
    branch = `build/${el('ghBuildType').value}-${Date.now()}`;
    await gh(`/repos/${repo}/git/refs`, 'POST', { ref: 'refs/heads/' + branch, sha: commit.sha });
    el('bldCancel').hidden = false; poll.tries = 0; poll.start = Date.now(); poll();
  } catch (e) { fail(e.message); }
};
el('bldCancel').onclick = async () => {
  try { if (run) await gh(`/repos/${repo}/actions/runs/${run.id}/cancel`, 'POST'); } catch (e) {}
  done(); status('Build dibatalkan.');
};
el('bldGet').onclick = () => window.AndroidBuild && AndroidBuild.popup();
el('bldCopy').onclick = () => { const t = el('bldLogBox').textContent; const a = document.createElement('textarea'); a.value = t; document.body.append(a); a.select(); document.execCommand('copy'); a.remove(); status('Log disalin.'); };
el('open-build').onclick = () => go('build-apk');
el('back-build').onclick = () => go('home');
})();
