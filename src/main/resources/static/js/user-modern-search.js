(function () {
    let panel;

    function ensurePanel() {
        if (panel) return panel;
        panel = document.createElement('div');
        panel.className = 'modern-search-panel d-none';
        document.body.appendChild(panel);
        return panel;
    }

    function getSuggestionItems() {
        return Array.from(document.querySelectorAll('.recipe-search-data .recipe-search-option'));
    }

    function positionPanel(input) {
        const box = input.getBoundingClientRect();
        const p = ensurePanel();
        p.style.left = `${box.left}px`;
        p.style.top = `${box.bottom + 8}px`;
        p.style.width = `${Math.max(box.width, 320)}px`;
    }

    function renderSuggestions(input) {
        const q = (input.value || '').trim().toLowerCase();
        const source = getSuggestionItems();
        const matches = source
            .filter(item => !q || (item.dataset.title || '').toLowerCase().includes(q))
            .slice(0, 6);

        const p = ensurePanel();
        if (!matches.length || document.activeElement !== input) {
            p.classList.add('d-none');
            return;
        }

        p.innerHTML = matches.map(item => `
            <button type="button" class="modern-search-item"
                    data-title="${escapeHtml(item.dataset.title || '')}">
                <img src="${escapeHtml(item.dataset.image || '')}" alt="">
                <span class="modern-search-copy">
                    <strong>${escapeHtml(item.dataset.title || 'Không tên')}</strong>
                    <small>
                        <i class="fa-solid fa-fire"></i> ${escapeHtml(item.dataset.calories || '0')} calo
                        <span class="mx-1">•</span>
                        <i class="fa-regular fa-clock"></i> ${escapeHtml(item.dataset.time || '0')} phút
                    </small>
                </span>
            </button>
        `).join('');
        positionPanel(input);
        p.classList.remove('d-none');
    }

    function escapeHtml(value) {
        return String(value)
            .replaceAll('&', '&amp;')
            .replaceAll('<', '&lt;')
            .replaceAll('>', '&gt;')
            .replaceAll('"', '&quot;')
            .replaceAll("'", '&#039;');
    }

    async function smoothLoad(url) {
        const targetUrl = new URL(url, window.location.href);
        targetUrl.hash = '';
        const previousY = window.scrollY;

        document.body.classList.add('smooth-loading');
        const response = await fetch(targetUrl.toString(), {
            headers: { 'X-Requested-With': 'fetch' }
        });
        if (!response.ok) throw new Error('Không thể tải kết quả');

        const html = await response.text();
        const doc = new DOMParser().parseFromString(html, 'text/html');
        const nextMain = doc.querySelector('main.page-main');
        const currentMain = document.querySelector('main.page-main');
        if (!nextMain || !currentMain) {
            window.location.href = url;
            return;
        }

        currentMain.style.opacity = '.45';
        currentMain.innerHTML = nextMain.innerHTML;
        requestAnimationFrame(() => {
            currentMain.style.opacity = '1';
            const maxY = Math.max(0, document.documentElement.scrollHeight - window.innerHeight);
            window.scrollTo(0, Math.min(previousY, maxY));
            document.body.classList.remove('smooth-loading');
        });
        window.history.pushState({}, '', url);
    }

    document.addEventListener('input', (event) => {
        const input = event.target.closest('input[type="search"][name="q"]');
        if (input) renderSuggestions(input);
    });

    document.addEventListener('focusin', (event) => {
        const input = event.target.closest('input[type="search"][name="q"]');
        if (input) renderSuggestions(input);
    });

    document.addEventListener('click', (event) => {
        const suggestion = event.target.closest('.modern-search-item');
        if (suggestion) {
            const input = document.querySelector('input[type="search"][name="q"]:focus')
                || document.querySelector('input[type="search"][name="q"]');
            if (input) {
                input.value = suggestion.dataset.title || '';
                ensurePanel().classList.add('d-none');
                input.closest('form')?.requestSubmit();
            }
            return;
        }
        if (!event.target.closest('.modern-search-panel') && !event.target.closest('input[type="search"][name="q"]')) {
            ensurePanel().classList.add('d-none');
        }
    });

    document.addEventListener('submit', (event) => {
        const form = event.target;
        if (!(form instanceof HTMLFormElement)) return;
        if ((form.method || 'get').toLowerCase() !== 'get') return;
        const action = form.getAttribute('action') || '';
        if (!action.includes('#recipe-results') && !action.includes('#circle-tools') && !action.includes('#circle-groups')) return;

        event.preventDefault();
        const url = new URL(form.action, window.location.href);
        new FormData(form).forEach((value, key) => {
            if (value !== '') url.searchParams.set(key, value);
            else url.searchParams.delete(key);
        });
        smoothLoad(url.toString()).catch(() => window.location.href = url.toString());
    });

    document.addEventListener('click', (event) => {
        const link = event.target.closest('a[href*="#recipe-results"], a[href*="#circle-tools"], a[href*="#circle-groups"]');
        if (!link || link.target || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        const href = link.href;
        if (!href || new URL(href).origin !== window.location.origin) return;
        event.preventDefault();
        smoothLoad(href).catch(() => window.location.href = href);
    });

    window.addEventListener('resize', () => {
        const input = document.querySelector('input[type="search"][name="q"]:focus');
        if (input && panel && !panel.classList.contains('d-none')) positionPanel(input);
    });
})();
