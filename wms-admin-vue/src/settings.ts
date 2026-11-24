interface ISettings {
  title: string
  shortTitle: string
  showSettings: boolean
  showTagsView: boolean
  showSidebarLogo: boolean
  fixedHeader: boolean
  errorLog: string[]
  sidebarTextTheme: boolean
  devServerPort: number
}

const settings: ISettings = {
  title: '心飞 WMS 仓储管理系统',
  shortTitle: '心飞 WMS',
  showSettings: false,
  showTagsView: false,
  showSidebarLogo: true,
  fixedHeader: true,
  errorLog: ['production'],
  sidebarTextTheme: false,
  devServerPort: 8080
}

export default settings
