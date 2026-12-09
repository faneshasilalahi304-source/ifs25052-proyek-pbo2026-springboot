package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.github.mvysny.kaributesting.v10.mock.MockInstantiatorV18;
import com.github.mvysny.kaributesting.v10.mock.MockService;
import com.github.mvysny.kaributesting.v10.mock.MockVaadinServlet;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.di.DefaultInstantiator;
import com.vaadin.flow.di.Instantiator;
import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.server.ServiceException;
import com.vaadin.flow.server.VaadinServletService;
import kotlin.jvm.functions.Function0;

import java.util.function.Function;

/**
 * Helper Karibu Testing untuk mendaftarkan seluruh rute aplikasi dan menyuntikkan
 * instance view/layout test tanpa butuh kontainer servlet penuh.
 */
final class KaribuTestSupport {

    private KaribuTestSupport() {
    }

    static void setup(Function<Class<?>, Object> factory) {
        Routes routes = new Routes().autoDiscoverViews("org.delcom.ifs25052proyekpbo2026springboot.framework.view");
        Function0<UI> uiFactory = UI::new;
        MockVaadinServlet servlet = new MockVaadinServlet(routes, uiFactory) {
            @Override
            protected VaadinServletService createServletService(DeploymentConfiguration deploymentConfiguration)
                    throws ServiceException {
                MockService service = new MockService(this, deploymentConfiguration, uiFactory) {
                    @Override
                    public Instantiator getInstantiator() {
                        DefaultInstantiator base = new DefaultInstantiator(this) {
                            @Override
                            public <T> T getOrCreate(Class<T> type) {
                                Object created = factory.apply(type);
                                if (created != null) {
                                    return type.cast(created);
                                }
                                return super.getOrCreate(type);
                            }
                        };
                        return new MockInstantiatorV18(base);
                    }
                };
                service.init();
                routes.register(service.getContext());
                return service;
            }
        };
        MockVaadin.setup(uiFactory, servlet);
    }
}
