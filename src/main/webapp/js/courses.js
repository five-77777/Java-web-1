(function () {
    'use strict';

    var statusBox = document.getElementById('status-box');
    var summary = document.getElementById('course-summary');
    var tableWrapper = document.getElementById('course-table-wrapper');
    var tableBody = document.getElementById('course-body');
    var refreshButton = document.getElementById('refresh-button');
    var retryButton = document.getElementById('retry-button');
    var loginLink = document.getElementById('login-link');

    var LOGIN_PAGE = './index.html';
    var REDIRECT_DELAY_MS = 2000;
    var redirectTimer = null;

    function hideElement(element) {
        element.hidden = true;
    }

    function showElement(element) {
        element.hidden = false;
    }

    function setStatus(kind, text, showSpinner) {
        statusBox.className = 'status-box status-' + kind;
        statusBox.textContent = '';
        if (showSpinner) {
            var spinner = document.createElement('span');
            spinner.className = 'spinner';
            spinner.setAttribute('aria-hidden', 'true');
            statusBox.appendChild(spinner);
        }
        if (text) {
            statusBox.appendChild(document.createTextNode(text));
        }
        showElement(statusBox);
    }

    function clearRedirectTimer() {
        if (redirectTimer !== null) {
            window.clearTimeout(redirectTimer);
            redirectTimer = null;
        }
    }

    function resetView() {
        clearRedirectTimer();
        hideElement(summary);
        hideElement(tableWrapper);
        hideElement(retryButton);
        hideElement(loginLink);
        tableBody.replaceChildren();
    }

    function showLoading() {
        resetView();
        refreshButton.disabled = true;
        setStatus('loading', '正在加载课程，请稍候…', true);
    }

    function showUnauthorized() {
        setStatus('warning', '尚未登录或登录状态已失效，即将返回登录页面…', false);
        showElement(loginLink);
        redirectTimer = window.setTimeout(function () {
            window.location.replace(LOGIN_PAGE);
        }, REDIRECT_DELAY_MS);
    }

    function showError(text) {
        setStatus('error', text, false);
        showElement(retryButton);
    }

    function createCell(text) {
        var cell = document.createElement('td');
        cell.textContent = text;
        return cell;
    }

    function renderCourses(courses) {
        if (courses.length === 0) {
            setStatus('empty', '暂无可选课程', false);
            return;
        }

        var fragment = document.createDocumentFragment();
        courses.forEach(function (course) {
            var row = document.createElement('tr');
            row.appendChild(createCell(course.courseId));
            row.appendChild(createCell(course.courseName));
            row.appendChild(createCell(course.teacherName));
            row.appendChild(createCell(String(course.credits)));
            row.appendChild(createCell(String(course.capacity)));
            row.appendChild(createCell(String(course.remaining)));
            fragment.appendChild(row);
        });
        tableBody.appendChild(fragment);

        summary.textContent = '共 ' + courses.length + ' 门可选课程';
        showElement(summary);
        showElement(tableWrapper);
        hideElement(statusBox);
    }

    async function loadCourses() {
        showLoading();

        try {
            var response = await fetch('./api/courses', {
                method: 'GET',
                credentials: 'same-origin',
                cache: 'no-store'
            });

            var result;
            try {
                result = await response.json();
            } catch (parseError) {
                throw new Error('服务器返回了无法解析的数据，请稍后重试');
            }

            if (response.status === 401 || (result && result.code === 'UNAUTHORIZED')) {
                showUnauthorized();
                return;
            }

            if (!response.ok || !result || result.code !== 'SUCCESS') {
                var serverMessage = result && typeof result.message === 'string' ? result.message : '';
                showError(serverMessage || ('课程加载失败（HTTP ' + response.status + '），请稍后重试'));
                return;
            }

            if (!Array.isArray(result.data)) {
                showError('课程数据格式不正确，请稍后重试');
                return;
            }

            renderCourses(result.data);
        } catch (error) {
            if (error instanceof TypeError) {
                showError('网络错误，无法连接服务器，请检查网络后重试');
            } else {
                showError(error.message || '课程加载失败，请稍后重试');
            }
        } finally {
            refreshButton.disabled = false;
        }
    }

    refreshButton.addEventListener('click', loadCourses);
    retryButton.addEventListener('click', loadCourses);
    loadCourses();
})();
