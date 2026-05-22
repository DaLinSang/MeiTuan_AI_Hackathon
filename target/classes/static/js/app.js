const API_BASE = '/api';

let currentScene = 'FAMILY';
let currentPlanId = null;
let currentPlanData = null;

function selectScene(scene, el) {
    currentScene = scene;
    document.querySelectorAll('.scene-card').forEach(c => c.classList.remove('active'));
    el.classList.add('active');

    const tag = document.getElementById('sceneTag');
    if (scene === 'FAMILY') {
        tag.textContent = '👨‍👩‍👧 家庭场景';
        document.getElementById('userInput').placeholder = '下午2点出发，想带孩子去亲子乐园，老婆在减肥想吃健康餐，安排一下...';
    } else {
        tag.textContent = '👫👫 朋友场景';
        document.getElementById('userInput').placeholder = '下午2点出发，4个人（2男2女）想出去逛逛，找个好吃的地方聚餐...';
    }
}

function usePrompt(scene) {
    currentScene = scene;
    document.querySelectorAll('.scene-card').forEach(c => {
        c.classList.toggle('active', c.dataset.scene === scene);
    });

    const tag = document.getElementById('sceneTag');
    const input = document.getElementById('userInput');
    if (scene === 'FAMILY') {
        tag.textContent = '👨‍👩‍👧 家庭场景';
        input.value = '今天下午是空的，想带老婆孩子出去玩几个小时，别离家太远，孩子5岁，老婆最近在减肥，帮我安排一下。';
    } else {
        tag.textContent = '👫👫 朋友场景';
        input.value = '今天下午空的，想和3个朋友出去玩4-5小时，总共4个人2男2女，找个好玩的地方逛逛再去吃顿好的。';
    }
}

async function generatePlan() {
    const userInput = document.getElementById('userInput').value.trim();
    if (!userInput) {
        alert('请输入你想怎么安排～');
        return;
    }

    document.getElementById('resultArea').style.display = 'none';
    document.getElementById('executeResult').style.display = 'none';
    document.getElementById('loadingArea').style.display = 'block';
    document.getElementById('btnGenerate').disabled = true;

    animateLoadingSteps();

    const requestBody = {
        userInput: userInput,
        sceneType: currentScene,
        maxDurationMinutes: 300,
        preferredStartTime: '14:00',
        groupSize: currentScene === 'FAMILY' ? 3 : 4,
        locationHint: '朝阳区'
    };

    try {
        const startTime = Date.now();
        const response = await fetch(API_BASE + '/plan/generate', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(requestBody)
        });

        if (!response.ok) {
            const errData = await response.json();
            throw new Error(errData.message || '方案生成失败');
        }

        const data = await response.json();
        currentPlanId = data.planId;
        currentPlanData = data;

        document.getElementById('loadingArea').style.display = 'none';
        displayPlan(data);
    } catch (error) {
        document.getElementById('loadingArea').style.display = 'none';
        alert('方案生成失败: ' + error.message);
    } finally {
        document.getElementById('btnGenerate').disabled = false;
    }
}

function animateLoadingSteps() {
    const steps = [document.getElementById('step1'), document.getElementById('step2'),
                   document.getElementById('step3'), document.getElementById('step4')];
    const texts = ['分析需求约束中...', '查询可选活动...', '匹配最佳餐厅...', '生成执行方案...'];
    const loadingText = document.getElementById('loadingText');

    let currentStep = 0;
    const interval = setInterval(() => {
        if (document.getElementById('loadingArea').style.display === 'none') {
            clearInterval(interval);
            return;
        }

        steps.forEach(s => s.classList.remove('active'));
        if (currentStep < steps.length) {
            steps[currentStep].classList.add('active');
            loadingText.textContent = texts[currentStep];
            currentStep++;
        }
    }, 600);
}

function displayPlan(data) {
    document.getElementById('resultTitle').textContent = '📋 ' + data.planName;
    document.getElementById('resultBadge').textContent = data.sceneTypeDesc || '方案已生成';
    document.getElementById('summaryTime').textContent = (data.startTime || '14:00') + ' - ' + (data.endTime || '19:00');
    document.getElementById('summaryPrice').textContent = data.totalPriceDisplay || '¥0';
    document.getElementById('summaryGenTime').textContent = (data.generationTimeMs / 1000).toFixed(1) + '秒';
    document.getElementById('summaryText').textContent = data.summaryText || '';

    renderTimeline(data.items || []);

    if (data.warnings && data.warnings.length > 0) {
        document.getElementById('warningsArea').style.display = 'block';
        const warningsList = document.getElementById('warningsList');
        warningsList.innerHTML = data.warnings.map(w => '<li>' + w + '</li>').join('');
    } else {
        document.getElementById('warningsArea').style.display = 'none';
    }

    document.getElementById('resultArea').style.display = 'block';
    document.getElementById('btnExecute').disabled = false;
    document.getElementById('btnShare').disabled = false;

    document.getElementById('resultArea').scrollIntoView({ behavior: 'smooth' });
}

function renderTimeline(items) {
    const timeline = document.getElementById('timeline');
    timeline.innerHTML = items.map((item, index) => {
        const cls = item.itemType === 'ACTIVITY' ? 'activity' : 'restaurant';
        const icon = item.itemTypeIcon || (item.itemType === 'ACTIVITY' ? '🎯' : '🍽️');
        const notes = item.notes ? '<div class="timeline-item-notes">' + item.notes + '</div>' : '';
        const rating = item.rating ? '<span class="timeline-item-rating">⭐ ' + item.rating + '</span>' : '';
        const address = item.address ? '<span>📍 ' + item.address + '</span>' : '';

        return '<div class="timeline-item ' + cls + '">' +
            '<div class="timeline-item-header">' +
                '<span class="timeline-item-icon">' + icon + '</span>' +
                '<span class="timeline-item-name">' + item.itemName + '</span>' +
                '<span class="timeline-item-time">' + (item.startTime || '') + ' - ' + (item.endTime || '') + '</span>' +
            '</div>' +
            '<div class="timeline-item-meta">' +
                '<span>⏱️ ' + (item.durationDisplay || item.durationMinutes + '分钟') + '</span>' +
                '<span>💰 ' + (item.priceDisplay || '¥' + item.price) + '</span>' +
                rating +
                address +
            '</div>' +
            notes +
        '</div>';
    }).join('');
}

async function executePlan() {
    if (!currentPlanId) {
        alert('请先生成方案');
        return;
    }

    document.getElementById('btnExecute').disabled = true;
    document.getElementById('btnExecute').textContent = '⏳ 执行中...';
    document.getElementById('executeResult').style.display = 'none';

    try {
        const response = await fetch(API_BASE + '/plan/execute', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ planId: currentPlanId, confirmAll: true })
        });

        if (!response.ok) {
            const errData = await response.json();
            throw new Error(errData.message || '执行失败');
        }

        const data = await response.json();
        displayExecuteResult(data);

        if (data.success) {
            triggerConfetti();
        }
    } catch (error) {
        alert('预订执行失败: ' + error.message);
    } finally {
        document.getElementById('btnExecute').disabled = false;
        document.getElementById('btnExecute').textContent = '🚀 一键执行全部预订';
    }
}

function displayExecuteResult(data) {
    const container = document.getElementById('executeResult');
    const icon = data.success ? '🎉' : '⚠️';
    const title = data.success ? '全部预订成功！' : '部分预订完成';
    const sub = data.summaryMessage || '';

    let ordersHtml = '';
    if (data.orderResults) {
        ordersHtml = data.orderResults.map(order => {
            const cls = order.success ? 'success' : 'failed';
            const statusIcon = order.success ? '✅' : '❌';
            return '<div class="execute-order-item ' + cls + '">' +
                '<span class="order-status-icon">' + statusIcon + '</span>' +
                '<div class="order-info">' +
                    '<div class="order-name">' + order.itemName + ' · ' + (order.orderType || '') + '</div>' +
                    (order.success
                        ? '<div class="order-code">确认码: ' + (order.confirmCode || '-') + '</div>'
                        : '<div class="order-error">' + (order.errorMsg || '') + '</div>'
                    ) +
                '</div>' +
            '</div>';
        }).join('');
    }

    container.innerHTML = '<div class="execute-result-header">' +
        '<div class="execute-result-icon">' + icon + '</div>' +
        '<div class="execute-result-title">' + title + '</div>' +
        '<div class="execute-result-sub">' + sub + '</div>' +
        '<div style="margin-top:8px;font-size:13px;color:var(--text-secondary);">' +
            '成功 ' + (data.successOrders || 0) + ' / ' + (data.totalOrders || 0) + ' 项' +
        '</div>' +
    '</div>' +
    '<div class="execute-order-list">' + ordersHtml + '</div>' +
    (data.success ? '<p style="text-align:center;color:var(--text-secondary);font-size:14px;margin-top:12px;">' +
        (data.shareMessage || '一切就绪，准备出发！') + '</p>' : '');

    container.style.display = 'block';
    container.scrollIntoView({ behavior: 'smooth' });
}

function sharePlan() {
    if (!currentPlanId) {
        alert('请先生成方案');
        return;
    }

    const preview = document.getElementById('sharePreview');
    if (currentPlanData && currentPlanData.summaryText) {
        preview.textContent = '📨 ' + currentPlanData.summaryText;
    }

    document.getElementById('shareModal').style.display = 'flex';
}

function closeShareModal() {
    document.getElementById('shareModal').style.display = 'none';
}

async function confirmShare() {
    const sharedTo = document.getElementById('shareTarget').value.trim() || '小张';
    const sharedByName = document.getElementById('shareByName').value.trim() || '小明';

    try {
        const response = await fetch(API_BASE + '/plan/share', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                planId: currentPlanId,
                sharedTo: sharedTo,
                sharedByName: sharedByName
            })
        });

        if (!response.ok) {
            throw new Error('分享失败');
        }

        const data = await response.json();
        document.getElementById('shareResult').textContent = data.message || '已分享！';

        setTimeout(() => {
            closeShareModal();
            document.getElementById('shareResult').textContent = '';
        }, 2000);
    } catch (error) {
        alert('分享失败: ' + error.message);
    }
}

function regeneratePlan() {
    document.getElementById('resultArea').style.display = 'none';
    document.getElementById('executeResult').style.display = 'none';
    document.getElementById('resultArea').scrollIntoView({ behavior: 'smooth' });
}

function triggerConfetti() {
    const canvas = document.getElementById('confettiCanvas');
    canvas.style.display = 'block';
    const ctx = canvas.getContext('2d');
    canvas.width = window.innerWidth;
    canvas.height = window.innerHeight;

    const colors = ['#FFD100', '#FF6B35', '#00C853', '#FF1744', '#2979FF', '#AA00FF', '#FF4081'];
    const particles = [];

    for (let i = 0; i < 120; i++) {
        particles.push({
            x: Math.random() * canvas.width,
            y: Math.random() * canvas.height - canvas.height,
            w: Math.random() * 10 + 5,
            h: Math.random() * 6 + 3,
            color: colors[Math.floor(Math.random() * colors.length)],
            vx: Math.random() * 4 - 2,
            vy: Math.random() * 3 + 2,
            rot: Math.random() * 360,
            rotSpeed: Math.random() * 6 - 3,
            opacity: 1
        });
    }

    let animationId;
    function animate() {
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        let alive = false;

        particles.forEach(p => {
            p.x += p.vx;
            p.y += p.vy;
            p.rot += p.rotSpeed;
            p.opacity -= 0.005;

            if (p.opacity <= 0 || p.y > canvas.height + 50) {
                return;
            }

            alive = true;
            ctx.save();
            ctx.translate(p.x, p.y);
            ctx.rotate(p.rot * Math.PI / 180);
            ctx.globalAlpha = Math.max(0, p.opacity);
            ctx.fillStyle = p.color;
            ctx.fillRect(-p.w / 2, -p.h / 2, p.w, p.h);
            ctx.restore();
        });

        if (alive) {
            animationId = requestAnimationFrame(animate);
        } else {
            canvas.style.display = 'none';
            ctx.clearRect(0, 0, canvas.width, canvas.height);
        }
    }

    animate();

    setTimeout(() => {
        particles.forEach(p => { p.opacity = -1; });
    }, 3500);
}

document.addEventListener('DOMContentLoaded', () => {
    document.getElementById('userInput').addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && e.ctrlKey) {
            generatePlan();
        }
    });
});