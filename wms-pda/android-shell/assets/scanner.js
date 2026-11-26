/**
 * WebView 壳里的 uni.scanCode 补丁。
 *
 * uni-app 的 H5 端没有原生扫码能力，这里用 camera + BarcodeDetector 实现；
 * 设备不支持 BarcodeDetector 时退化为手输条码，保证作业流程不被中断。
 */
(function () {
  if (window.__xfScanPatched) {
    return;
  }
  window.__xfScanPatched = true;

  function fallback(opts) {
    var overlay = document.createElement('div');
    overlay.id = 'xf-scan-overlay';
    overlay.style.cssText = 'position:fixed;inset:0;z-index:99999;background:rgba(15,23,42,.92);display:flex;flex-direction:column;align-items:center;justify-content:center;padding:24px;box-sizing:border-box;';
    var title = document.createElement('div');
    title.textContent = '手工输入条码';
    title.style.cssText = 'color:#fff;font-size:16px;margin-bottom:14px;';
    var input = document.createElement('input');
    input.type = 'text';
    input.placeholder = '扫描或输入条码';
    input.style.cssText = 'width:100%;max-width:420px;padding:12px;border-radius:6px;border:1px solid #475569;font-size:16px;';
    var row = document.createElement('div');
    row.style.cssText = 'display:flex;gap:12px;margin-top:18px;';
    var ok = document.createElement('button');
    ok.textContent = '确定';
    ok.style.cssText = 'padding:8px 24px;border:0;border-radius:6px;background:#2563eb;color:#fff;font-size:15px;';
    var cancel = document.createElement('button');
    cancel.textContent = '取消';
    cancel.style.cssText = 'padding:8px 24px;border:0;border-radius:6px;background:#334155;color:#fff;font-size:15px;';
    row.appendChild(ok);
    row.appendChild(cancel);
    overlay.appendChild(title);
    overlay.appendChild(input);
    overlay.appendChild(row);
    document.body.appendChild(overlay);
    input.focus();

    function close() {
      if (overlay.parentNode) {
        overlay.parentNode.removeChild(overlay);
      }
    }
    ok.onclick = function () {
      var value = input.value.trim();
      close();
      if (value) {
        if (opts.success) {
          opts.success({ result: value, scanType: 'manual' });
        }
      } else if (opts.fail) {
        opts.fail({ errMsg: 'scanCode:fail cancel' });
      }
      if (opts.complete) {
        opts.complete({});
      }
    };
    cancel.onclick = function () {
      close();
      if (opts.fail) {
        opts.fail({ errMsg: 'scanCode:fail cancel' });
      }
      if (opts.complete) {
        opts.complete({});
      }
    };
  }

  function setInputValue(input, value) {
    input.value = value;
    input.dispatchEvent(new Event('input', { bubbles: true }));
    input.dispatchEvent(new Event('change', { bubbles: true }));
  }

  function deviceInputOf(el) {
    var parent = el.parentNode;
    if (parent && parent.querySelector) {
      var same = parent.querySelector('input');
      if (same) {
        return same;
      }
    }
    var label = el.closest ? el.closest('.label') : parent;
    var next = label ? label.nextElementSibling : null;
    if (next) {
      if (next.tagName === 'INPUT') {
        return next;
      }
      var inner = next.querySelector ? next.querySelector('input') : null;
      if (inner) {
        return inner;
      }
    }
    return null;
  }

  function visibleInputs() {
    return Array.prototype.filter.call(document.querySelectorAll('input'), function (input) {
      return input.offsetParent !== null && input.type !== 'hidden';
    });
  }

  function targetInputOf(el, text) {
    var input = deviceInputOf(el);
    if (input) {
      return input;
    }
    var list = visibleInputs();
    if (!list.length) {
      return null;
    }
    if (text.indexOf('库位') >= 0) {
      return list.find(function (i) {
        var p = (i.placeholder || '').toUpperCase();
        return p.indexOf('库位') >= 0 || p.indexOf('LOC') >= 0;
      }) || null;
    }
    if (text.indexOf('货品') >= 0) {
      return list.find(function (i) {
        return (i.placeholder || '').indexOf('货品') >= 0;
      }) || null;
    }
    return list.find(function (i) {
      var p = (i.placeholder || '').toUpperCase();
      return p.indexOf('设备') >= 0 || p.indexOf('DEV') >= 0;
    }) || list[0];
  }

  document.addEventListener('click', function (e) {
    var el = e.target;
    if (!el || !el.textContent || el.textContent.trim().indexOf('扫码') !== 0) {
      return;
    }
    if (el.closest && el.closest('#xf-scan-overlay')) {
      return;
    }
    var text = el.textContent.trim();
    var input = targetInputOf(el, text);
    e.preventDefault();
    e.stopPropagation();
    fallback({
      success: function (res) {
        var value = String(res.result || '').trim().toUpperCase();
        if (input) {
          setInputValue(input, value);
        } else {
          window.dispatchEvent(new CustomEvent('xf-scan', { detail: { code: value } }));
        }
      }
    });
  }, true);

  function install() {
    console.log('xf-scan: install, uni=' + (typeof window.uni));
    if (!window.uni) {
      return false;
    }
    if (window.uni.scanCode && window.uni.scanCode.__xfPatched) {
      return true;
    }

    function scanCode(opts) {
      opts = opts || {};
      if (!navigator.mediaDevices || !window.BarcodeDetector) {
        fallback(opts);
        return;
      }

      var overlay = document.createElement('div');
      overlay.style.cssText = 'position:fixed;inset:0;z-index:99999;background:#0f172a;display:flex;flex-direction:column;align-items:center;justify-content:center;';
      var tip = document.createElement('div');
      tip.textContent = '将条码放入取景框';
      tip.style.cssText = 'color:#fff;font-size:14px;padding:12px;';
      var video = document.createElement('video');
      video.setAttribute('playsinline', 'true');
      video.style.cssText = 'width:92%;max-height:70vh;background:#000;object-fit:cover;border-radius:8px;';
      var cancel = document.createElement('button');
      cancel.textContent = '取消';
      cancel.style.cssText = 'margin-top:14px;padding:8px 22px;border:0;border-radius:6px;background:#334155;color:#fff;font-size:14px;';
      overlay.appendChild(tip);
      overlay.appendChild(video);
      overlay.appendChild(cancel);
      document.body.appendChild(overlay);

      var stream = null;
      var raf = 0;
      var finished = false;
      var detector = null;

      function cleanup() {
        finished = true;
        if (raf) {
          cancelAnimationFrame(raf);
        }
        if (stream) {
          stream.getTracks().forEach(function (track) { track.stop(); });
        }
        if (overlay.parentNode) {
          overlay.parentNode.removeChild(overlay);
        }
      }

      function done(value, format) {
        if (finished) {
          return;
        }
        cleanup();
        if (opts.success) {
          opts.success({ result: value, scanType: format || 'Barcode' });
        }
        if (opts.complete) {
          opts.complete({});
        }
      }

      cancel.onclick = function () {
        cleanup();
        if (opts.fail) {
          opts.fail({ errMsg: 'scanCode:fail cancel' });
        }
        if (opts.complete) {
          opts.complete({});
        }
      };

      navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: 'environment' } } })
        .then(function (s) {
          stream = s;
          video.srcObject = s;
          return video.play();
        })
        .then(function () {
          detector = new BarcodeDetector({
            formats: ['ean_13', 'ean_8', 'code_128', 'code_39', 'qr_code', 'upc_a', 'upc_e', 'itf']
          });
          var canvas = document.createElement('canvas');
          var ctx = canvas.getContext('2d');
          function tick() {
            if (finished) {
              return;
            }
            if (video.readyState >= 2 && video.videoWidth > 0) {
              canvas.width = video.videoWidth;
              canvas.height = video.videoHeight;
              ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
              detector.detect(canvas).then(function (codes) {
                if (codes && codes.length) {
                  done(codes[0].rawValue, codes[0].format);
                }
              }).catch(function () {});
            }
            raf = requestAnimationFrame(tick);
          }
          tick();
        })
        .catch(function () {
          cleanup();
          fallback(opts);
        });
    }

    scanCode.__xfPatched = true;
    try {
      Object.defineProperty(window.uni, 'scanCode', {
        configurable: true,
        writable: true,
        value: scanCode
      });
      return true;
    } catch (e) {
      try {
        window.uni.scanCode = scanCode;
        return true;
      } catch (ignored) {
        return false;
      }
    }
  }

  if (!install()) {
    var retries = 0;
    var timer = setInterval(function () {
      retries += 1;
      if (install() || retries > 20) {
        clearInterval(timer);
      }
    }, 100);
  }
})();
