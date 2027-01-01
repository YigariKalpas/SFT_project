import { bootstrap } from '@/bootstrap'
import { createPortalRouter } from '@/router'
import { setActivePortal } from '@/portals/context'
import routes from '@/portals/student/routes'

setActivePortal('student')
bootstrap(createPortalRouter('student', routes))
