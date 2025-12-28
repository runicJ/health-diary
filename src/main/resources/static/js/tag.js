document.addEventListener('DOMContentLoaded', () => {

    document.querySelectorAll('.tag-input-wrapper').forEach(wrapper => {

        const input = wrapper.querySelector('.tag-search-input');
        const suggestionsBox = wrapper.querySelector('.tag-suggestions-box');
        const selectedBox = wrapper.querySelector('.tag-selected-box');
        const tagsField = wrapper.querySelector('input[type=hidden]');

        if (!input || !suggestionsBox || !selectedBox || !tagsField) return;

        const selectedTags = [];

        /** 선택된 태그 렌더링 */
        function renderSelectedTags() {
            selectedBox.innerHTML = '';

            selectedTags.forEach((tag, idx) => {
                const pill = document.createElement('span');
                pill.className = 'selected-tag-pill';
                pill.textContent = (tag.emoji ? tag.emoji + ' ' : '') + tag.name;

                const removeBtn = document.createElement('span');
                removeBtn.textContent = " ×";
                removeBtn.className = "tag-remove-btn";
                removeBtn.style.cursor = "pointer";

                removeBtn.addEventListener('click', (e) => {
                    e.stopPropagation();
                    selectedTags.splice(idx, 1);
                    renderSelectedTags();
                });

                pill.appendChild(removeBtn);
                selectedBox.appendChild(pill);
            });

            tagsField.value = selectedTags.map(t => t.name).join(', ');
        }

        /** 수정 초기값 복구 */
        if (tagsField.value && tagsField.value.trim().length > 0) {
            tagsField.value.split(',')
                .map(v => v.trim())
                .filter(v => v.length > 0)
                .forEach(name => selectedTags.push({ name }));

            renderSelectedTags();
        }

        /** 자동완성 */
        input.addEventListener('input', () => {
            const q = input.value.trim();
            suggestionsBox.innerHTML = '';

            if (q.length === 0) return;

            fetch('/api/tags/search?q=' + encodeURIComponent(q))
                .then(resp => resp.json())
                .then(data => {
                    suggestionsBox.innerHTML = '';

                    data.forEach(tag => {
                        const btn = document.createElement('button');
                        btn.type = 'button';
                        btn.className = 'tag-pill';
                        btn.textContent = (tag.emoji ? tag.emoji + ' ' : '') + tag.name;

                        btn.addEventListener('click', () => {
                            if (!selectedTags.some(t => t.name === tag.name)) {
                                selectedTags.push(tag);
                                renderSelectedTags();
                            }
                        });

                        suggestionsBox.appendChild(btn);
                    });
                });
        });

    });
});