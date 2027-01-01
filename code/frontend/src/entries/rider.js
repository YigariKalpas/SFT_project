import { bootstrap } from '@/bootstrap'
import { createPortalRouter } from '@/router'
import { setActivePortal } from '@/portals/context'
import routes from '@/portals/rider/routes'

setActivePortal('rider')
bootstrap(createPortalRouter('rider', routes))
