/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.genericattributes.service.entrytype;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.genericattributes.business.Entry;
import fr.paris.lutece.plugins.genericattributes.business.Field;
import fr.paris.lutece.plugins.genericattributes.business.Response;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;

/**
 * A sortable list answers with the choices of its own question only, each one once (G03-3)
 */
public class SelectOrderChoicesTest extends LuteceTestCase
{
    private static final int ID_ENTRY = 876701;

    private static Field field( int nId, String strCode )
    {
        Field field = new Field( );
        field.setIdField( nId );
        field.setCode( strCode );
        field.setValue( "v" + nId );
        field.setTitle( "t" + nId );
        return field;
    }

    private static Entry entry( boolean bMandatory )
    {
        Entry entry = new Entry( );
        entry.setIdEntry( ID_ENTRY );
        entry.setMandatory( bMandatory );
        List<Field> listFields = new ArrayList<>( );
        listFields.add( field( 1, IEntryTypeService.FIELD_ANSWER_CHOICE ) );
        listFields.add( field( 2, IEntryTypeService.FIELD_ANSWER_CHOICE ) );
        listFields.add( field( 3, "anonymizable" ) );
        entry.setFields( listFields );
        return entry;
    }

    @Test
    public void testOnlyTheChoicesOfTheQuestion( )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( "attribute" + ID_ENTRY, "a=3;a=1;a=1;a=999;a=2;a=1" );
        List<Response> listResponse = new ArrayList<>( );

        new TestEntryTypeSelectOrder( ).getResponseData( entry( false ), request, listResponse, Locale.FRENCH );

        assertEquals( List.of( 1, 2 ), listResponse.stream( ).map( r -> r.getField( ).getIdField( ) ).collect( Collectors.toList( ) ) );
    }

    @Test
    public void testMandatoryWithoutTheParameter( )
    {
        List<Response> listResponse = new ArrayList<>( );

        assertNotNull( new TestEntryTypeSelectOrder( ).getResponseData( entry( true ), new MockHttpServletRequest( ), listResponse, Locale.FRENCH ) );
    }

    private static final class TestEntryTypeSelectOrder extends AbstractEntryTypeSelectOrder
    {
        @Override
        public String getTemplateHtmlForm( Entry entry, boolean bDisplayFront )
        {
            return "";
        }

        @Override
        public String getTemplateCreate( Entry entry, boolean bDisplayFront )
        {
            return "";
        }

        @Override
        public String getTemplateModify( Entry entry, boolean bDisplayFront )
        {
            return "";
        }
    }
}
