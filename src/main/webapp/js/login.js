(function () {
    'use strict';

    var form = document.getElementById('login-form');
    var studentIdInput = document.getElementById('student-id');
    var passwordInput = document.getElementById('password');
    var loginButton = document.getElementById('login-button');
    var messageBox = document.getElementById('login-message');

    // 按错误码和 HTTP 状态码提供兜底提示（不以中文 message 作为唯一判断依据）
    var CODE_MESSAGES = {
        INVALID_PARAMETER: '请输入有效的学号和密码',
        INVALID_CREDENTIALS: '学号或密码错误',
        INTERNAL_ERROR: '服务器内部错误，请稍后重试'
    };
    var STATUS_MESSAGES = {
        400: '学号和密码参数无效',
        401: '学号或密码错误',
        500: '服务器内部错误，请稍后重试'
    };

    function showMessage(text) {
        messageBox.textContent = text;
        messageBox.hidden = false;
    }

    function setLoading(loading) {
        loginButton.disabled = loading;
        loginButton.textContent = loading ? '登录中…' : '登录';
    }

    async function submitLogin(event) {
        event.preventDefault();
        messageBox.hidden = true;
        setLoading(true);

        var body = new URLSearchParams();
        // 学号与密码按原始输入提交，不做去空格或大小写转换
        body.append('studentId', studentIdInput.value);
        body.append('password', passwordInput.value);

        try {
            var response = await fetch('./api/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
                body: body,
                credentials: 'same-origin'
            });

            var result;
            try {
                result = await response.json();
            } catch (parseError) {
                throw new Error('服务器返回了无法解析的数据，请稍后重试');
            }

            if (!response.ok || !result || result.code !== 'SUCCESS') {
                var errorCode = result && typeof result.code === 'string' ? result.code : '';
                var serverMessage = result && typeof result.message === 'string' ? result.message : '';
                showMessage(
                    serverMessage
                    || CODE_MESSAGES[errorCode]
                    || STATUS_MESSAGES[response.status]
                    || ('登录失败（HTTP ' + response.status + '）')
                );
                return;
            }

            // 登录成功：会话 Cookie 由浏览器自动保存，直接进入课程页面
            window.location.replace('./courses.html');
        } catch (error) {
            if (error instanceof TypeError) {
                showMessage('网络错误，无法连接服务器，请检查网络后重试');
            } else {
                showMessage(error.message || '登录失败，请稍后重试');
            }
        } finally {
            setLoading(false);
        }
    }

    form.addEventListener('submit', submitLogin);
    studentIdInput.focus();
})();
