package org.rabochaya.projects;

/** Fixed two-dimensional EPSG operation. The datum step uses ellipsoidal height zero. */
final class CrsTransform {
    private static final double HALF_PI=Math.PI/2;
    private final String method;
    private final Ellipsoid ellipsoid;
    private final Helmert datum;
    private final TransverseMercator transverse;
    private final double lon0,lat0,x0,y0,scale,n,rho0;

    CrsTransform(String method, double[] p, double[] shift) {
        this.method=method;
        ellipsoid=new Ellipsoid(p[0],p[1]);
        lat0=Math.toRadians(p[2]);
        lon0=Math.toRadians(p[3]);
        x0=p[5];
        y0=p[6];
        datum=shift.length==0?null:new Helmert(shift);
        transverse="tmerc".equals(method)?new TransverseMercator(p[0],1-p[1]/p[0],p[4]):null;
        double first=Math.toRadians(p[7]),second=Math.toRadians(p[8]);
        switch(method) {
            case "lcc":
                double t1=ellipsoid.t(first),t2=ellipsoid.t(second),m1=ellipsoid.m(first);
                n=Math.abs(first-second)<1e-12?Math.sin(first):Math.log(m1/ellipsoid.m(second))/Math.log(t1/t2);
                scale=p[4]*p[0]*m1/(n*Math.pow(t1,n));
                rho0=scale*Math.pow(ellipsoid.t(lat0),n);
                break;
            case "stere":
                n=Math.copySign(1,lat0);
                double e=ellipsoid.e;
                scale=p[7]!=0?p[0]*ellipsoid.m(first)/ellipsoid.t(Math.abs(first)):
                    2*p[0]*p[4]/Math.sqrt(Math.pow(1+e,1+e)*Math.pow(1-e,1-e));
                rho0=0;
                break;
            default:
                n=0;
                scale=p[0]*p[4];
                rho0=transverse==null?0:transverse.forward(lat0,0)[1];
        }
    }

    double[] forward(double lat,double lon) {
        double[] point={Math.toRadians(lon),Math.toRadians(lat)};
        if(datum!=null)point=datum.forward(point);
        double phi=point[1], lambda=longitude(point[0]-lon0);
        double x,y;
        switch(method) {
            case "geog": return new double[]{Math.toDegrees(point[0]),Math.toDegrees(phi)};
            case "tmerc":
                double[] projected=transverse.forward(phi,lambda);
                x=projected[0]; y=projected[1]-rho0;
                break;
            case "lcc":
                double rho=scale*Math.pow(ellipsoid.t(phi),n),angle=n*lambda;
                x=rho*Math.sin(angle); y=rho0-rho*Math.cos(angle);
                break;
            case "stere":
                double radius=scale*ellipsoid.t(n*phi);
                x=radius*Math.sin(lambda); y=-n*radius*Math.cos(lambda);
                break;
            case "merc": x=scale*lambda; y=-scale*Math.log(ellipsoid.t(phi)); break;
            case "webmerc": x=scale*lambda; y=scale*Math.log(Math.tan(Math.PI/4+phi/2)); break;
            case "eqc": x=scale*lambda; y=ellipsoid.a*(phi-lat0); break;
            default: throw new IllegalArgumentException("Неизвестный метод проекции");
        }
        return new double[]{x+x0,y+y0};
    }

    Coordinates.Position inverse(double east,double north) {
        double x=east-x0,y=north-y0;
        double[] point;
        switch(method) {
            case "geog": point=new double[]{Math.toRadians(east),Math.toRadians(north)}; break;
            case "tmerc": point=transverse.inverse(x,y+rho0); break;
            case "lcc":
                double sign=Math.copySign(1,n);
                double radius=sign*Math.hypot(x,rho0-y);
                point=new double[]{Math.atan2(sign*x,sign*(rho0-y))/n,ellipsoid.phi(Math.pow(radius/scale,1/n))};
                break;
            case "stere":
                point=new double[]{Math.atan2(x,-n*y),n*ellipsoid.phi(Math.hypot(x,y)/scale)};
                break;
            case "merc": point=new double[]{x/scale,ellipsoid.phi(Math.exp(-y/scale))}; break;
            case "webmerc": point=new double[]{x/scale,2*Math.atan(Math.exp(y/scale))-HALF_PI}; break;
            case "eqc": point=new double[]{x/scale,y/ellipsoid.a+lat0}; break;
            default: throw new IllegalArgumentException("Неизвестный метод проекции");
        }
        point[0]=longitude(point[0]+lon0);
        if(datum!=null)point=datum.inverse(point);
        return new Coordinates.Position(Math.toDegrees(point[1]),Math.toDegrees(point[0]));
    }

    private static double longitude(double radians) {
        double turn=2*Math.PI;
        radians%=turn;
        return radians>Math.PI?radians-turn:radians< -Math.PI?radians+turn:radians;
    }

    private static final class Ellipsoid {
        final double a,e,e2;
        Ellipsoid(double a,double b) {
            this.a=a;
            double ratio=b/a;
            e2=1-ratio*ratio;
            e=Math.sqrt(e2);
        }
        double m(double phi) {
            double sin=Math.sin(phi);
            return Math.cos(phi)/Math.sqrt(1-e2*sin*sin);
        }
        double t(double phi) {
            double eSin=e*Math.sin(phi);
            return Math.tan((HALF_PI-phi)/2)/Math.pow((1-eSin)/(1+eSin),e/2);
        }
        double phi(double t) {
            double lat=HALF_PI-2*Math.atan(t);
            for(int i=0;i<15;i++) {
                double eSin=e*Math.sin(lat);
                double next=HALF_PI-2*Math.atan(t*Math.pow((1-eSin)/(1+eSin),e/2));
                if(Math.abs(next-lat)<1e-14)return next;
                lat=next;
            }
            return lat;
        }
        double[] cartesian(double[] point) {
            double lat=point[1],lon=point[0],sin=Math.sin(lat);
            double prime=a/Math.sqrt(1-e2*sin*sin),equatorial=prime*Math.cos(lat);
            return new double[]{equatorial*Math.cos(lon),equatorial*Math.sin(lon),prime*(1-e2)*sin};
        }
        double[] angular(double[] point) {
            double radial=Math.hypot(point[0],point[1]);
            double lon=Math.atan2(point[1],point[0]),lat=Math.atan2(point[2],radial*(1-e2));
            for(int i=0;i<12;i++) {
                double sin=Math.sin(lat),prime=a/Math.sqrt(1-e2*sin*sin);
                double next=Math.atan2(point[2]+prime*e2*sin,radial);
                if(Math.abs(next-lat)<1e-14)return new double[]{lon,next};
                lat=next;
            }
            return new double[]{lon,lat};
        }
    }

    private static final class Helmert {
        final Ellipsoid source,destination;
        final double x,y,z,rx,ry,rz,scale;
        final boolean inverted;
        Helmert(double[] p) {
            source=new Ellipsoid(p[0],p[1]);
            destination=new Ellipsoid(p[2],p[3]);
            x=p[4]; y=p[5]; z=p[6];
            double arcSecond=Math.PI/648000;
            rx=p[7]*arcSecond; ry=p[8]*arcSecond; rz=p[9]*arcSecond;
            scale=1+p[10]*1e-6;
            inverted=p[11]!=0;
        }
        double[] forward(double[] point) {return destination.angular(apply(source.cartesian(point),inverted));}
        double[] inverse(double[] point) {return source.angular(apply(destination.cartesian(point),!inverted));}
        private double[] apply(double[] p,boolean inverse) {
            if(!inverse)return new double[]{x+scale*(p[0]-rz*p[1]+ry*p[2]),
                y+scale*(rz*p[0]+p[1]-rx*p[2]),z+scale*(-ry*p[0]+rx*p[1]+p[2])};
            double u=(p[0]-x)/scale,v=(p[1]-y)/scale,w=(p[2]-z)/scale;
            return new double[]{u+rz*v-ry*w,-rz*u+v+rx*w,ry*u-rx*v+w};
        }
    }
}
