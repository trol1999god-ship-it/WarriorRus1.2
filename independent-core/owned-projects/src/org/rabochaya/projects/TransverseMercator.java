package org.rabochaya.projects;

/** Ellipsoidal Krüger transverse Mercator to order n⁶, with radians at the projection boundary. */
final class TransverseMercator {
    private final double eccentricity, scale;
    private final double[] alpha, beta;

    TransverseMercator(double a, double flattening, double k) {
        double n=flattening/(2-flattening), n2=n*n, n3=n2*n, n4=n3*n, n5=n4*n, n6=n5*n;
        eccentricity=Math.sqrt(flattening*(2-flattening));
        scale=k*a/(1+n)*(1+n2/4+n4/64+n6/256);
        alpha=new double[]{0,n/2-2*n2/3+5*n3/16+41*n4/180-127*n5/288+7891*n6/37800,
            13*n2/48-3*n3/5+557*n4/1440+281*n5/630-1983433*n6/1935360,
            61*n3/240-103*n4/140+15061*n5/26880+167603*n6/181440,
            49561*n4/161280-179*n5/168+6601661*n6/7257600,34729*n5/80640-3418889*n6/1995840,212378941*n6/319334400};
        beta=new double[]{0,n/2-2*n2/3+37*n3/96-n4/360-81*n5/512+96199*n6/604800,
            n2/48+n3/15-437*n4/1440+46*n5/105-1118711*n6/3870720,
            17*n3/480-37*n4/840-209*n5/4480+5569*n6/90720,
            4397*n4/161280-11*n5/504-830251*n6/7257600,4583*n5/161280-108847*n6/3991680,20648693*n6/638668800};
    }

    double[] forward(double lat, double longitudeFromMeridian) {
        double tau=Math.tan(lat), tp=conformalTangent(tau);
        double xi0=Math.atan2(tp,Math.cos(longitudeFromMeridian));
        double eta0=asinh(Math.sin(longitudeFromMeridian)/Math.hypot(tp,Math.cos(longitudeFromMeridian)));
        double xi=xi0, eta=eta0;
        for(int j=1;j<=6;j++) {
            xi+=alpha[j]*Math.sin(2*j*xi0)*Math.cosh(2*j*eta0);
            eta+=alpha[j]*Math.cos(2*j*xi0)*Math.sinh(2*j*eta0);
        }
        return new double[]{scale*eta,scale*xi};
    }

    double[] inverse(double east, double north) {
        double eta=east/scale, xi=north/scale, eta0=eta, xi0=xi;
        for(int j=1;j<=6;j++) {
            xi0-=beta[j]*Math.sin(2*j*xi)*Math.cosh(2*j*eta);
            eta0-=beta[j]*Math.cos(2*j*xi)*Math.sinh(2*j*eta);
        }
        double sh=Math.sinh(eta0), co=Math.cos(xi0);
        double tp=Math.sin(xi0)/Math.hypot(sh,co), tau=tp;
        double e2=eccentricity*eccentricity;
        for(int i=0;i<10;i++) {
            double estimate=conformalTangent(tau);
            double step=(tp-estimate)/Math.hypot(1,estimate)*(1+(1-e2)*tau*tau)/((1-e2)*Math.hypot(1,tau));
            tau+=step;
            if(Math.abs(step)<1e-13*Math.max(1,Math.abs(tau)))break;
        }
        return new double[]{Math.atan2(sh,co),Math.atan(tau)};
    }

    private double conformalTangent(double tau) {
        double sin=eccentricity*tau/Math.hypot(1,tau);
        double sigma=Math.sinh(eccentricity*.5*Math.log((1+sin)/(1-sin)));
        return tau*Math.hypot(1,sigma)-sigma*Math.hypot(1,tau);
    }

    private static double asinh(double x) {
        return Math.copySign(Math.log(Math.abs(x)+Math.hypot(1,x)),x);
    }
}
