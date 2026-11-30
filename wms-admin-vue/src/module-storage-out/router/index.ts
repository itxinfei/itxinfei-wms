import Layout from '@/layout/index.vue'
export default [
  {
    path: '/manage-storage-out',
    component: Layout,
    redirect: 'noredirect',
    name: 'ManageStorageOut',
    meta: {
      title: '出库管理',
      icon: 'storageOut'
    },
    children: [
      {
        path: 'list-out',
        component: () =>
          import(
            /* webpackChunkName: "list-out" */ '@/module-storage-out/pages/list-out/index.vue'
          ),
        name: 'ManageStorageOutList',
        meta: {
          title: '出库单'
        }
      },
      {
        path: 'list-out/details/:id',
        component: () =>
          import(
            /* webpackChunkName: "list-out" */ '@/module-storage-out/pages/list-out-add/index.vue'
          ),
        name: 'ManageStorageInListAdd',
        meta: {
          title: '新增出库单',
          activeMenu: '/manage-storage-out/list-out',
          hidden: true
        }
      },
      {
        path: 'list-out/list-detail/:id',
        component: () =>
          import(
            /* webpackChunkName: "list" */ '@/module-storage-out/pages/list-out-details/index.vue'
          ),
        name: 'ManageStorageOutListDetails',
        meta: {
          title: '查看出库单详情',
          activeMenu: '/manage-storage-out/list-out',
          hidden: true
        }
      },
      {
        path: 'wave',
        component: () =>
          import(
            /* webpackChunkName: "wave" */ '@/module-storage-out/pages/wave/index.vue'
          ),
        name: 'ManageStorageOutWave',
        meta: {
          title: '波次管理'
        }
      },
      {
        path: 'task-picking',
        component: () =>
          import(
            /* webpackChunkName: "task-picking" */ '@/module-storage-out/pages/task-picking/index.vue'
          ),
        name: 'ManageStorageOutTaskPicking',
        meta: {
          title: '拣货任务'
        }
      },
      {
        path: 'task-picking/sure/:id',
        component: () =>
          import(
            /* webpackChunkName: "task-picking" */ '@/module-storage-out/pages/task-picking-sure/index.vue'
          ),
        name: 'ManageStorageOutTaskPickingSure',
        meta: {
          title: '拣货确认',
          activeMenu: '/manage-storage-out/task-picking',
          hidden: true
        }
      },
      {
        path: 'task-picking/sure/:id/:detail',
        component: () =>
          import(
            /* webpackChunkName: "task-picking" */ '@/module-storage-out/pages/task-picking-sure/index.vue'
          ),
        name: 'ManageStorageOutTaskPickingSure',
        meta: {
          title: '拣货详情',
          activeMenu: '/manage-storage-out/task-picking',
          hidden: true
        }
      },
      {
        path: 'manage-task-transfer',
        component: () =>
          import(
            /* webpackChunkName: "list" */ '@/module-storage-out/pages/task-transfer/index.vue'
          ),
        name: 'ManageStorageOutTaskTransfer',
        meta: {
          title: '交接任务'
        }
      }
    ]
  }
]
