import { bootstrap } from '@/bootstrap'
import { createPortalRouter } from '@/router'
import { setActivePortal } from '@/portals/context'
import routes from '@/portals/station/routes'

setActivePortal('station')
bootstrap(createPortalRouter('station', routes))
