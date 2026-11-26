/**
 * UI 样式守卫：只抓“裸值”和 !important，不接管格式偏好。
 * 存量违规由 scripts/ui-check.mjs 用基线吸收，新增违规直接失败。
 */
module.exports = {
  plugins: ['stylelint-declaration-strict-value'],
  rules: {
    'scale-unlimited/declaration-strict-value': [
      [
        '/color$/',
        'background',
        'fill',
        'stroke',
        'box-shadow',
        'border-radius',
        'padding',
        'padding-top',
        'padding-right',
        'padding-bottom',
        'padding-left',
        'margin',
        'margin-top',
        'margin-right',
        'margin-bottom',
        'margin-left',
        'gap',
        'row-gap',
        'column-gap',
        'font-size',
        'line-height'
      ],
      {
        ignoreValues: [
          'transparent',
          'currentColor',
          'inherit',
          'none',
          'auto',
          'unset',
          'initial',
          '0',
          '0px',
          '100%',
          '50%'
        ],
        severity: 'error',
        message: '禁止裸值：颜色用 var(--wms-*)，间距用 var(--space-*)，圆角用 var(--radius-*)，字号用 var(--font-*)'
      }
    ],
    'declaration-no-important': [
      true,
      {
        severity: 'error',
        message: '不要用 !important：优先改组件变量或包一层项目组件'
      }
    ]
  },
  overrides: [
    { files: ['**/*.vue'], customSyntax: 'postcss-html' },
    { files: ['**/*.scss'], customSyntax: 'postcss-scss' }
  ],
  ignoreFiles: [
    'src/styles/**',
    'src/assets/custom-theme/**',
    'src/assets/iconfont/**',
    'node_modules/**',
    'dist/**',
    '**/*.min.css'
  ]
}
